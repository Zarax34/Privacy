package com.example.dailytaskmonitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var taskId: String? = null
    private var isTaskConfirmed = false
    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth

    override fun onCreate() {
        super.onCreate()
        database = FirebaseDatabase.getInstance()
        auth = FirebaseAuth.getInstance()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        taskId = intent?.getStringExtra("TASK_ID")
        val taskTitle = intent?.getStringExtra("TASK_TITLE") ?: "Task Time"

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, createNotification(taskTitle), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(1, createNotification(taskTitle))
        }

        startAlarm()
        listenForConfirmation()

        return START_STICKY
    }

    private fun startAlarm() {
        if (mediaPlayer == null) {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            mediaPlayer = MediaPlayer.create(this, alarmSound)
            mediaPlayer?.isLooping = true
            mediaPlayer?.start()
        }
    }

    private fun listenForConfirmation() {
        val userId = auth.currentUser?.uid ?: return
        if (taskId == null) return

        database.getReference("users").child(userId).child("tasks").child(taskId!!)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val status = snapshot.child("status").getValue(String::class.java)
                    if (status == "confirmed") {
                        stopSelf() // Stop service and alarm
                    } else if (status == "pending") {
                        // If status goes back to pending (rejected), ensure alarm is playing
                        if (mediaPlayer?.isPlaying == false) {
                            mediaPlayer?.start()
                        }
                    } else if (status == "done") {
                         // User said done, waiting for supervisor.
                         // Requirement: Alarm must NOT stop until confirmed.
                         // "لا يتوقف الصوت حتى يؤكّد كل من المستخدم والمراقب إنجاز المهمة"
                         // So we keep playing.
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun createNotification(title: String): Notification {
        val channelId = "ALARM_CHANNEL"
        val channelName = "Task Alarm"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH)
            channel.setSound(null, null) // We play sound manually via MediaPlayer
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("ALARM: $title")
            .setContentText("Complete the task now! Alarm is active.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
