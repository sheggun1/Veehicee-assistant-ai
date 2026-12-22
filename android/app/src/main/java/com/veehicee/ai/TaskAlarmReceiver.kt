package com.veehicee.ai

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("task_id") ?: return
        try {
            if (!Python.isStarted()) Python.start(AndroidPlatform(context))
            Python.getInstance().getModule("engine").callAttr("set_data_dir", context.filesDir.absolutePath)
            val raw = Python.getInstance().getModule("engine").callAttr("get_task", taskId).toString()
            val result = org.json.JSONObject(raw)
            if (!result.optBoolean("ok")) return
            val task = result.getJSONObject("task")
            val actionIntent = Intent(context, TaskExecutionActivity::class.java).apply {
                putExtra("task_id", taskId)
                putExtra("action", task.optString("action"))
                putExtra("payload", task.optString("payload"))
            }
            val pending = PendingIntent.getActivity(
                context, taskId.hashCode(), actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "veehicee_task_alerts"
            if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(
                    NotificationChannel(channelId, "Scheduled tasks", NotificationManager.IMPORTANCE_HIGH)
                )
            }
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("VEEHICEE AI task is due")
                .setContentText(task.optString("instruction", "Tap to continue your scheduled task."))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            manager.notify(taskId.hashCode(), notification)
            Python.getInstance().getModule("engine").callAttr("mark_task", taskId, "due")
        } catch (e: Exception) {
            Log.e("VEEHICEE_AI", "Task alarm failed: $taskId", e)
        }
    }
}
