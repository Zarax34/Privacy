package com.example.dailytaskmonitor

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.dailytaskmonitor.databinding.ActivitySupervisorHomeBinding
import com.example.dailytaskmonitor.models.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.zxing.integration.android.IntentIntegrator

class SupervisorHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySupervisorHomeBinding
    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth
    private var linkedUserId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySupervisorHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        checkLinkedUser()

        binding.scanQrButton.setOnClickListener {
            val integrator = IntentIntegrator(this)
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
            integrator.setPrompt("Scan User QR Code")
            integrator.setCameraId(0)
            integrator.setBeepEnabled(false)
            integrator.initiateScan()
        }
    }

    private fun checkLinkedUser() {
        val supervisorId = auth.currentUser?.uid ?: return
        database.getReference("supervisors").child(supervisorId).child("linkedUserId")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    linkedUserId = snapshot.getValue(String::class.java)
                    if (linkedUserId != null) {
                        binding.linkedUserText.text = "Linked User: $linkedUserId"
                        loadUserTasks(linkedUserId!!)
                    } else {
                        binding.linkedUserText.text = "No User Linked"
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun loadUserTasks(userId: String) {
        database.getReference("users").child(userId).child("tasks")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val tasks = mutableListOf<Task>()
                    for (data in snapshot.children) {
                        val task = data.getValue(Task::class.java)
                        if (task != null) {
                            tasks.add(task)
                        }
                    }
                    setupRecyclerView(tasks)
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun setupRecyclerView(tasks: List<Task>) {
        val adapter = TasksAdapter(tasks) { task, approved ->
            if (linkedUserId != null && task.taskId != null) {
                val newStatus = if (approved) "confirmed" else "pending" // If rejected, go back to pending (alarm restarts)
                database.getReference("users").child(linkedUserId!!).child("tasks")
                    .child(task.taskId).child("status").setValue(newStatus)
            }
        }
        binding.supervisorTasksRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.supervisorTasksRecyclerView.adapter = adapter
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
        if (result != null) {
            if (result.contents != null) {
                val scannedUserId = result.contents
                linkUser(scannedUserId)
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data)
        }
    }

    private fun linkUser(userId: String) {
        val supervisorId = auth.currentUser?.uid ?: return
        database.getReference("supervisors").child(supervisorId).child("linkedUserId").setValue(userId)
            .addOnSuccessListener {
                Toast.makeText(this, "User Linked Successfully", Toast.LENGTH_SHORT).show()
                // Subscribe to User's topic
                com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("supervisor_$userId")
            }
    }
}

class TasksAdapter(
    private val tasks: List<Task>,
    private val onAction: (Task, Boolean) -> Unit
) : RecyclerView.Adapter<TasksAdapter.TaskViewHolder>() {

    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title: TextView = itemView.findViewById(R.id.itemTaskTitle)
        val time: TextView = itemView.findViewById(R.id.itemTaskTime)
        val status: TextView = itemView.findViewById(R.id.itemTaskStatus)
        val actionsLayout: View = itemView.findViewById(R.id.supervisorActionsLayout)
        val btnApprove: Button = itemView.findViewById(R.id.btnApprove)
        val btnReject: Button = itemView.findViewById(R.id.btnReject)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): TaskViewHolder {
        val view = android.view.LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]
        holder.title.text = task.title
        holder.time.text = task.time
        holder.status.text = "Status: ${task.status}"

        if (task.status == "done") {
            holder.actionsLayout.visibility = View.VISIBLE
            holder.btnApprove.setOnClickListener { onAction(task, true) }
            holder.btnReject.setOnClickListener { onAction(task, false) }
        } else {
            holder.actionsLayout.visibility = View.GONE
        }
    }

    override fun getItemCount() = tasks.size
}
