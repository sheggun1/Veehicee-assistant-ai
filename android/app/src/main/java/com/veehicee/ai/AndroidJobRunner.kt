package com.veehicee.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.json.JSONObject

/**
 * Executes only explicit, locally supported actions. External communications
 * are opened as drafts; public or financial actions are never silently executed.
 */
object AndroidJobRunner {
    fun execute(context: Context, task: JSONObject): String {
        val action = task.optString("action")
        val payload = runCatching { JSONObject(task.optString("payload", "{}")) }.getOrDefault(JSONObject())
        val taskId = task.optString("id")
        val engine = runCatching {
            if (!com.chaquo.python.Python.isStarted()) {
                com.chaquo.python.Python.start(com.chaquo.python.android.AndroidPlatform(context))
            }
            com.chaquo.python.Python.getInstance().getModule("engine").also {
                it.callAttr("set_data_dir", context.filesDir.absolutePath)
            }
        }.getOrNull()

        fun mark(status: String) { runCatching { engine?.callAttr("mark_task", taskId, status) } }
        return try {
            when (action) {
                "open_url" -> {
                    var url = payload.optString("url")
                    if (url.startsWith("www.", true)) url = "https://$url"
                    val uri = Uri.parse(url)
                    require(uri.scheme == "https" || uri.scheme == "http") { "Only http/https website links can be opened." }
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    mark("completed")
                    "Website opened."
                }
                "web_search" -> {
                    val query = payload.optString("query").ifBlank { task.optString("instruction") }
                    require(query.isNotBlank()) { "Tell me what to search for." }
                    val uri = Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    mark("completed")
                    "Web search opened."
                }
                "copy_text" -> {
                    val text = payload.optString("text")
                    require(text.isNotBlank()) { "There is no text to copy." }
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("VEEHICEE AI", text))
                    mark("completed")
                    "Text copied to clipboard."
                }
                "save_note" -> {
                    val text = payload.optString("text")
                    require(text.isNotBlank()) { "There is no note text." }
                    val prefs = context.getSharedPreferences("veehicee_notes", Context.MODE_PRIVATE)
                    val existing = prefs.getString("notes", "").orEmpty()
                    val entry = System.currentTimeMillis().toString() + "\t" + text.replace("\n", " ")
                    prefs.edit().putString("notes", (entry + "\n" + existing).take(100_000)).apply()
                    mark("completed")
                    "Note saved on this phone."
                }
                "whatsapp_message_draft", "media_post_draft" -> {
                    val handoff = Intent(context, TaskExecutionActivity::class.java).apply {
                        putExtra("task_id", taskId)
                        putExtra("action", action)
                        putExtra("payload", payload.toString())
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(handoff)
                    "Opened the requested app handoff. Review the action in that app."
                }
                "sensitive_action" -> {
                    mark("failed")
                    "Blocked: financial or public actions need explicit approval and a secure integration. Nothing was sent, paid, deleted or published."
                }
                else -> "Saved as a reminder. This instruction does not match an executable action yet."
            }
        } catch (error: Exception) {
            mark("failed")
            "Could not execute: " + (error.localizedMessage ?: "Android rejected the action.")
        }
    }
}
