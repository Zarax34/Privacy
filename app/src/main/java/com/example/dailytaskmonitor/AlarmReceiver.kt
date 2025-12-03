package com.example.dailytaskmonitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.example.dailytaskmonitor.ALARM_TRIGGER" || intent.action == Intent.ACTION_BOOT_COMPLETED) {

            // Start the Service to play sound (Foreground Service)
            val serviceIntent = Intent(context, AlarmService::class.java).apply {
                putExtra("TASK_ID", intent.getStringExtra("TASK_ID"))
                putExtra("TASK_TITLE", intent.getStringExtra("TASK_TITLE"))
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }

            // Start the Full Screen Activity
            val activityIntent = Intent(context, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("TASK_ID", intent.getStringExtra("TASK_ID"))
                putExtra("TASK_TITLE", intent.getStringExtra("TASK_TITLE"))
            }
            context.startActivity(activityIntent)
        }
    }
}
