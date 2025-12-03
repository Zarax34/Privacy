package com.example.dailytaskmonitor

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.example.dailytaskmonitor.databinding.ActivityAlarmBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class AlarmActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlarmBinding
    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth
    private var taskId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Make full screen and show over lock screen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            // Deprecated flags for API < 27
            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        binding = ActivityAlarmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = FirebaseDatabase.getInstance()
        auth = FirebaseAuth.getInstance()

        taskId = intent.getStringExtra("TASK_ID")
        val taskTitle = intent.getStringExtra("TASK_TITLE")

        binding.alarmTaskTitle.text = taskTitle ?: "TASK TIME!"

        binding.btnTaskDone.setOnClickListener {
            markTaskAsDone()
        }

        listenToTaskStatus()
    }

    private fun markTaskAsDone() {
        val userId = auth.currentUser?.uid ?: return
        if (taskId != null) {
            database.getReference("users").child(userId).child("tasks").child(taskId!!)
                .child("status").setValue("done")

            binding.btnTaskDone.isEnabled = false
            binding.btnTaskDone.text = "Waiting for Supervisor..."
            binding.alarmStatusText.text = "Waiting for Supervisor Confirmation..."
        }
    }

    private fun listenToTaskStatus() {
        val userId = auth.currentUser?.uid ?: return
        if (taskId == null) return

        database.getReference("users").child(userId).child("tasks").child(taskId!!)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val status = snapshot.child("status").getValue(String::class.java)

                    if (status == "confirmed") {
                        // Supervisor approved. Stop everything.
                        finish()
                    } else if (status == "pending") {
                        // Supervisor rejected.
                        binding.btnTaskDone.isEnabled = true
                        binding.btnTaskDone.text = getString(R.string.btn_task_done)
                        binding.alarmStatusText.text = getString(R.string.supervisor_rejected)
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    override fun onBackPressed() {
        // Disable back button to prevent closing the alarm
    }
}
