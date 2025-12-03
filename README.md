# DailyTask Monitor - Project Setup

This is a complete Android Studio project for the DailyTask Monitor app.

## Prerequisites
1.  **Android Studio** (Latest version recommended, Hedgehog or newer).
2.  **Firebase Account**.

## Step 1: Firebase Setup (Crucial)
The app **will not work** without a valid `google-services.json` file.

1.  Go to [Firebase Console](https://console.firebase.google.com/).
2.  Create a new project named `DailyTaskMonitor`.
3.  Add an Android app to the project:
    *   Package name: `com.example.dailytaskmonitor`
    *   SHA-1 is optional for this phase but recommended if you use Google Sign-In (we are using Email/Password, so it's fine).
4.  **Download `google-services.json`**.
5.  **Place the file** inside the `app/` folder of this project:
    *   Path: `DailyTaskMonitor/app/google-services.json`

## Step 2: Enable Firebase Services
In the Firebase Console:
1.  **Authentication**:
    *   Go to Build > Authentication.
    *   Click "Get Started".
    *   Enable **Email/Password** provider.
2.  **Realtime Database**:
    *   Go to Build > Realtime Database.
    *   Create Database.
    *   Start in **Test Mode** (or update rules to allow read/write for authenticated users).
    *   **Rules**:
        ```json
        {
          "rules": {
            ".read": "auth != null",
            ".write": "auth != null"
          }
        }
        ```

## Step 3: Build and Run
1.  Open Android Studio.
2.  Select "Open" and choose the `DailyTaskMonitor` folder.
3.  Sync Gradle (it might happen automatically).
4.  Connect an Android device or start an Emulator.
    *   **Important**: Since this app uses heavy background services and alarms, testing on a **real device** is recommended.
5.  Run the app.

## Step 4: Permissions
When you first run the app on a device (Android 10+):
1.  Grant **Notification Permission** when prompted.
2.  The app will open system settings for **"Display over other apps"**. You MUST find "DailyTask Monitor" and enable this switch. This is required for the full-screen alarm.
3.  (Android 12+) The app might ask for **"Alarms & Reminders"** permission. Enable it.

## Usage Guide
1.  **Create Two Accounts**:
    *   Register one account as **User**.
    *   Register another account as **Supervisor** on a second device (or logout/login).
2.  **Link Accounts**:
    *   **User**: Login -> You will see a QR Code.
    *   **Supervisor**: Login -> Click "Scan User QR" -> Scan the User's screen.
3.  **Create Task**:
    *   **User**: Set a time 1-2 minutes from now -> Click "Add Task" -> Click "Save Daily Tasks".
4.  **Wait for Alarm**:
    *   Wait for the time to come.
    *   The alarm screen should appear even if the phone is locked.
    *   Sound will play.
5.  **Stop Alarm**:
    *   **User**: Click "I have finished the task". (Sound continues, buttons disable).
    *   **Supervisor**: Will see the task marked as "Done". Click "Confirm".
    *   **Result**: Alarm screen closes and sound stops on User device.

## Troubleshooting
*   **Alarm not showing on lock screen?** specific Xiaomi/Oppo/Vivo devices have aggressive battery savers. You must enable "Autostart" and "Show on Lock screen" in App Info settings manually for these brands.
