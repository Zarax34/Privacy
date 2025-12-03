package com.example.dailytaskmonitor

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.dailytaskmonitor.databinding.ActivityLoginBinding
import com.example.dailytaskmonitor.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        // Check if user is already signed in
        val currentUser = auth.currentUser
        if (currentUser != null) {
            checkUserRoleAndRedirect(currentUser.uid)
        }

        binding.loginButton.setOnClickListener {
            val email = binding.emailEditText.text.toString()
            val password = binding.passwordEditText.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                loginOrRegister(email, password)
            } else {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loginOrRegister(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    checkUserRoleAndRedirect(user!!.uid)
                } else {
                    // If sign in fails, try to register
                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(this) { registerTask ->
                            if (registerTask.isSuccessful) {
                                val user = auth.currentUser
                                saveUserToDb(user!!.uid, email)
                            } else {
                                Toast.makeText(this, "Authentication failed.", Toast.LENGTH_SHORT).show()
                            }
                        }
                }
            }
    }

    private fun saveUserToDb(userId: String, email: String) {
        val selectedRoleId = binding.roleRadioGroup.checkedRadioButtonId
        val role = if (selectedRoleId == R.id.radioUser) "user" else "supervisor"

        val newUser = User(userId, email, role)

        val dbRef = if (role == "user") {
            database.getReference("users").child(userId)
        } else {
            database.getReference("supervisors").child(userId)
        }

        dbRef.setValue(newUser).addOnCompleteListener {
            if (it.isSuccessful) {
                redirectBasedOnRole(role)
            }
        }
    }

    private fun checkUserRoleAndRedirect(userId: String) {
        // Check in users node first
        database.getReference("users").child(userId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    redirectBasedOnRole("user")
                } else {
                    // Check supervisors
                    database.getReference("supervisors").child(userId).addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(supSnapshot: DataSnapshot) {
                            if (supSnapshot.exists()) {
                                redirectBasedOnRole("supervisor")
                            } else {
                                // Data might be missing, allow re-saving
                                Toast.makeText(this@LoginActivity, "User data not found, please login again.", Toast.LENGTH_SHORT).show()
                                auth.signOut()
                            }
                        }
                        override fun onCancelled(error: DatabaseError) {}
                    })
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun redirectBasedOnRole(role: String) {
        val intent = if (role == "user") {
            Intent(this, UserHomeActivity::class.java)
        } else {
            Intent(this, SupervisorHomeActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
