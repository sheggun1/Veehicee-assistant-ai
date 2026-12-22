package com.veehicee.ai

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("task_id") ?: return
        try {
            if (!Python.isStarted()) Python.start(AndroidPlatform(context))
            Python.getInstance().getModule("engine")
                .callAttr("set_data_dir", context.filesDir.absolutePath)
            val result = Python.getInstance().getModule("engine")
                .callAttr("get_task", taskId).toString()
            val task = org.json.JSONObject(result)
            if (task.optBoolean("ok")) {
                val action = task.getJSONObject("task").optString("action")
                val payload = task.getJSONObject("task").optString("payload")
                val launch = Intent(context, TaskExecutionActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra("task_id", taskId)
                    putExtra("action", action)
                    putExtra("payload", payload)
                }
                context.startActivity(launch)
            }
        } catch (e: Exception) {
            Log.e("VEEHICEE_AI", "Task alarm failed: $taskId", e)
        }
    }
}
