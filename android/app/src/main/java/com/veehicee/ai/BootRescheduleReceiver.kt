package com.veehicee.ai

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import org.json.JSONArray
import java.time.OffsetDateTime

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            if (!Python.isStarted()) Python.start(AndroidPlatform(context))
            val py = Python.getInstance().getModule("engine")
            py.callAttr("set_data_dir", context.filesDir.absolutePath)
            val rows = JSONArray(py.callAttr("list_scheduled_tasks").toString())
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val at = OffsetDateTime.parse(row.getString("scheduled_at")).toInstant().toEpochMilli()
                if (at > System.currentTimeMillis()) TaskScheduler.schedule(context, row.getString("id"), at)
            }
        } catch (_: Exception) {
            // The next app launch can restore alarms if the device was not ready yet.
        }
    }
}
