package com.veehicee.ai

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import org.json.JSONObject

/**
 * Handoff to target apps. WhatsApp auto-send is optional and only attempted
 * when the user explicitly enables it in VEEHICEE AI settings.
 * Instagram's final publish action remains in Instagram.
 */
class TaskExecutionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent.getStringExtra("action").orEmpty()
        val taskId = intent.getStringExtra("task_id").orEmpty()
        val payload = runCatching { JSONObject(intent.getStringExtra("payload").orEmpty()) }.getOrDefault(JSONObject())
        when (action) {
            "whatsapp_message_draft" -> {
                val phone = payload.optString("phone").filter { it.isDigit() || it == '+' }
                val message = payload.optString("message")
                if (phone.isNotBlank() && message.isNotBlank()) {
                    val prefs = getSharedPreferences("settings", 0)
                    if (prefs.getBoolean("auto_send_whatsapp", false)) {
                        prefs.edit()
                            .putString("pending_whatsapp_task", taskId)
                            .putString("pending_whatsapp_message", message)
                            .putLong("pending_whatsapp_at", System.currentTimeMillis())
                            .apply()
                    }
                    val uri = Uri.parse("https://wa.me/${phone.replace("+", "")}?text=${Uri.encode(message)}")
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } else {
                    Toast.makeText(this, "Add a WhatsApp number and put the exact message in quotation marks before scheduling.", Toast.LENGTH_LONG).show()
                }
            }
            "media_post_draft" -> {
                val requestedName = payload.optString("filename")
                val mediaUri = runCatching {
                    payload.optString("media_uri").ifBlank {
                        if (requestedName.isNotBlank()) GallerySearch.find(this, requestedName, 5).firstOrNull()?.uri.orEmpty() else ""
                    }
                }.getOrDefault("")
                if (mediaUri.isNotBlank()) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, Uri.parse(mediaUri))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        setPackage("com.instagram.android")
                    }
                    runCatching { startActivity(share) }
                        .onFailure { Toast.makeText(this, "Instagram is not installed or could not accept this image.", Toast.LENGTH_LONG).show() }
                } else Toast.makeText(this, "Image not found. Check the filename and Gallery permission.", Toast.LENGTH_LONG).show()
            }
            "open_url", "web_search", "copy_text", "save_note", "sensitive_action" -> {
                val task = JSONObject().put("id", taskId).put("action", action).put("payload", payload.toString())
                    .put("instruction", intent.getStringExtra("instruction").orEmpty())
                val result = AndroidJobRunner.execute(this, task)
                Toast.makeText(this, result, Toast.LENGTH_LONG).show()
            }
            else -> Toast.makeText(this, "Your VEEHICEE AI task is due. This action still needs an execution adapter.", Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
