package com.example.dailytaskmonitor

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.dailytaskmonitor.databinding.ActivityUserHomeBinding
import com.example.dailytaskmonitor.models.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import java.util.Calendar

class UserHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUserHomeBinding
    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth
    private var selectedHour = 0
    private var selectedMinute = 0
    private var currentUserId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()
        currentUserId = auth.currentUser?.uid ?: ""

        setupQrCode()
        setupTimePicker()
        setupStartTimePicker()
        setupAddTask()
        setupSaveTasks()
        checkPermissions()
        listenForTasks()
        setupTestAlarm()
    }

    private fun setupQrCode() {
        if (currentUserId.isNotEmpty()) {
            try {
                val barcodeEncoder = BarcodeEncoder()
                val bitmap: Bitmap = barcodeEncoder.encodeBitmap(currentUserId, BarcodeFormat.QR_CODE, 400, 400)
                binding.qrCodeImageView.setImageBitmap(bitmap)
                binding.userIdTextView.text = "ID: $currentUserId"
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupTimePicker() {
        binding.timePickerButton.setOnClickListener {
            val calendar = Calendar.getInstance()
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)

            TimePickerDialog(this, { _, h, m ->
                selectedHour = h
                selectedMinute = m
                binding.selectedTimeText.text = String.format("%02d:%02d", h, m)
            }, hour, minute, true).show()
        }
    }

    private fun setupStartTimePicker() {
        binding.startTimePickerButton.setOnClickListener {
            val calendar = Calendar.getInstance()
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)

            TimePickerDialog(this, { _, h, m ->
                binding.startTimeText.text = String.format("%02d:%02d", h, m)
                scheduleDayStart(h, m)
            }, hour, minute, true).show()
        }
    }

    private fun scheduleDayStart(hour: Int, minute: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, DayStartReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            1001, // Unique ID for DayStart
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }

        // If time has passed, schedule for tomorrow
        if (cal.timeInMillis < System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent
                )
            } else {
                 val intentSettings = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                 startActivity(intentSettings)
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                pendingIntent
            )
        }

        // Save preference to Firebase
        database.getReference("users").child(currentUserId).child("startTime")
            .setValue(String.format("%02d:%02d", hour, minute))

        Toast.makeText(this, "Day Start Scheduled for ${String.format("%02d:%02d", hour, minute)}", Toast.LENGTH_SHORT).show()
    }

    private fun setupAddTask() {
        binding.addTaskButton.setOnClickListener {
            val title = binding.taskTitleInput.text.toString()
            val time = binding.selectedTimeText.text.toString()

            if (title.isNotEmpty() && time != "--:--") {
                val taskId = database.getReference("users").child(currentUserId).child("tasks").push().key
                val task = Task(taskId, title, time, "pending")

                if (taskId != null) {
                    database.getReference("users").child(currentUserId).child("tasks").child(taskId).setValue(task)
                    binding.taskTitleInput.text.clear()
                    binding.selectedTimeText.text = "--:--"
                    Toast.makeText(this, "Task Added", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSaveTasks() {
        binding.saveDailyTasksButton.setOnClickListener {
            // In a real app, this might trigger a specific "Day Started" flag
            // For now, we just ensure alarms are set for all pending tasks
            scheduleAlarmsForToday()

            // Send Notification to Supervisor (if we had their ID or a shared topic)
            // Here assuming User and Supervisor subscribe to a topic based on UserId
            // FcmHelper.sendNotificationToTopic("supervisor_$currentUserId", "Tasks Ready", "User has set their tasks.")

            Toast.makeText(this, "Tasks Saved & Alarms Set", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupTestAlarm() {
        binding.testAlarmButton.setOnClickListener {
            // Trigger alarm immediately for testing
            val intent = Intent(this, AlarmReceiver::class.java).apply {
                action = "com.example.dailytaskmonitor.ALARM_TRIGGER"
                putExtra("TASK_ID", "test_task")
                putExtra("TASK_TITLE", "Test Task")
            }
            sendBroadcast(intent)
        }
    }

    private fun scheduleAlarmsForToday() {
        val tasksRef = database.getReference("users").child(currentUserId).child("tasks")
        tasksRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (data in snapshot.children) {
                    val task = data.getValue(Task::class.java)
                    if (task != null && task.status != "confirmed") {
                        setAlarmForTask(task)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun setAlarmForTask(task: Task) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            action = "com.example.dailytaskmonitor.ALARM_TRIGGER"
            putExtra("TASK_ID", task.taskId)
            putExtra("TASK_TITLE", task.title)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            task.taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val parts = task.time?.split(":")
        if (parts?.size == 2) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, parts[0].toInt())
                set(Calendar.MINUTE, parts[1].toInt())
                set(Calendar.SECOND, 0)
            }

            if (cal.timeInMillis > System.currentTimeMillis()) {
                // Schedule exact alarm
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            cal.timeInMillis,
                            pendingIntent
                        )
                    } else {
                         val intentSettings = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                         startActivity(intentSettings)
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        cal.timeInMillis,
                        pendingIntent
                    )
                }
            }
        }
    }

    private fun listenForTasks() {
        database.getReference("users").child(currentUserId).child("tasks")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    binding.tasksContainer.removeAllViews()
                    for (data in snapshot.children) {
                        val task = data.getValue(Task::class.java)
                        if (task != null) {
                            val view = layoutInflater.inflate(R.layout.item_task, null)
                            view.findViewById<TextView>(R.id.itemTaskTitle).text = task.title
                            view.findViewById<TextView>(R.id.itemTaskTime).text = task.time
                            view.findViewById<TextView>(R.id.itemTaskStatus).text = "Status: ${task.status}"
                            binding.tasksContainer.addView(view)
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 100)
        }

        // Check for Overlay permission
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, 200)
        }

        // Check for Exact Alarm permission (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
             val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
             if (!alarmManager.canScheduleExactAlarms()) {
                 val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                 startActivity(intent)
             }
        }
    }
}
