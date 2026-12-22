package com.veehicee.ai

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import org.json.JSONObject

/**
 * A transparent, user-visible execution handoff. External apps still own their
 * account authentication and final send/publish controls.
 */
class TaskExecutionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent.getStringExtra("action").orEmpty()
        val payload = runCatching { JSONObject(intent.getStringExtra("payload").orEmpty()) }.getOrDefault(JSONObject())
        when (action) {
            "whatsapp_message_draft" -> {
                val phone = payload.optString("phone").filter { it.isDigit() || it == '+' }
                val message = payload.optString("message")
                if (phone.isNotBlank() && message.isNotBlank()) {
                    val uri = Uri.parse("https://wa.me/${phone.replace("+", "")}?text=${Uri.encode(message)}")
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } else {
                    Toast.makeText(this, "Add a WhatsApp number and message before scheduling.", Toast.LENGTH_LONG).show()
                }
            }
            "media_post_draft" -> {
                val uriText = payload.optString("media_uri")
                if (uriText.isNotBlank()) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, Uri.parse(uriText))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        setPackage("com.instagram.android")
                    }
                    runCatching { startActivity(share) }
                        .onFailure { Toast.makeText(this, "Instagram is not installed or could not accept this image.", Toast.LENGTH_LONG).show() }
                } else Toast.makeText(this, "Select a Gallery image before scheduling.", Toast.LENGTH_LONG).show()
            }
            else -> Toast.makeText(this, "Your VEEHICEE AI task is due.", Toast.LENGTH_LONG).show()
        }
        finish()
    }
}
