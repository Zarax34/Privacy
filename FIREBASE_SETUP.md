# Firebase Setup Instructions

To make this app functional, you need to connect it to Firebase.

1.  **Create Project**: Go to [https://console.firebase.google.com/](https://console.firebase.google.com/) and create a new project.
2.  **Add Android App**:
    *   Package Name: `com.example.dailytaskmonitor`
3.  **Download Config**:
    *   Download `google-services.json`.
    *   Move it to: `app/google-services.json`.
4.  **Enable Database**:
    *   Go to "Realtime Database" -> Create -> Start in Test Mode.
5.  **Enable Auth**:
    *   Go to "Authentication" -> Sign-in method -> Enable Email/Password.
