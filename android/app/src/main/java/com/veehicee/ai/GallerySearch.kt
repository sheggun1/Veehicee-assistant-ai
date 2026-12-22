package com.veehicee.ai

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore

data class GalleryImage(val id: Long, val name: String, val uri: String, val dateAdded: Long)

object GallerySearch {
    fun find(context: Context, query: String, limit: Int = 50): List<GalleryImage> {
        val images = mutableListOf<GalleryImage>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )
        val selection = "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?"
        val args = arrayOf("%${query.replace("%", "").replace("_", "")}%")
        val sort = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection, selection, args, sort
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            while (cursor.moveToNext() && images.size < limit) {
                val id = cursor.getLong(idCol)
                images += GalleryImage(
                    id,
                    cursor.getString(nameCol) ?: "",
                    ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id).toString(),
                    cursor.getLong(dateCol)
                )
            }
        }
        return images
    }
}
