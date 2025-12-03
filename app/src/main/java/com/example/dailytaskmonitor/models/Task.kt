package com.example.dailytaskmonitor.models

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class Task(
    val taskId: String? = null,
    val title: String? = null,
    val time: String? = null, // HH:MM
    val status: String? = "pending", // pending, done, confirmed
    val messageToSupervisor: String? = ""
)
