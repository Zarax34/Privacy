package com.example.dailytaskmonitor.models

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class User(
    val userId: String? = null,
    val email: String? = null,
    val role: String? = null, // "user" or "supervisor"
    val startTime: String? = "06:00"
)
