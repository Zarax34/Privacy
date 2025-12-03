package com.example.dailytaskmonitor

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object FcmHelper {
    // IMPORTANT: Replace this with your actual Server Key from Firebase Console -> Project Settings -> Cloud Messaging (Legacy API)
    // For Production, you should NEVER put this key in the app code. Use a backend server (Cloud Functions).
    // This is purely for demonstration purposes in this standalone prototype.
    private const val SERVER_KEY = "YOUR_SERVER_KEY_HERE"

    fun sendNotificationToTopic(topic: String, title: String, body: String) {
        GlobalScope.launch(Dispatchers.IO) {
            try {
                val url = URL("https://fcm.googleapis.com/fcm/send")
                val conn = url.openConnection() as HttpURLConnection
                conn.useCaches = false
                conn.doInput = true
                conn.doOutput = true
                conn.requestMethod = "POST"
                conn.setRequestProperty("Authorization", "key=$SERVER_KEY")
                conn.setRequestProperty("Content-Type", "application/json")

                val json = JSONObject()
                json.put("to", "/topics/$topic")

                val notification = JSONObject()
                notification.put("title", title)
                notification.put("body", body)
                json.put("notification", notification)

                val wr = OutputStreamWriter(conn.outputStream)
                wr.write(json.toString())
                wr.flush()
                wr.close() // Close the output stream

                val responseCode = conn.responseCode
                Log.d("FCM", "Response Code: $responseCode")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
