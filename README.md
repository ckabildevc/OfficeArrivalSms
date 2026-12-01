# Office Arrival SMS

Android app (Kotlin, Compose) that SMSes your office manager automatically when you reach the office
(geofence + 11:00-12:00 window, Mon-Fri, once per day). Personal use / sideloaded APK.

## Build
Open in Android Studio and Run, or `gradle assembleDebug` (Android Studio creates the Gradle wrapper on first open)
(APK: `app/build/outputs/apk/debug/app-debug.apk`). Needs Android SDK 34 + JDK 17.

## First-time setup on the phone
1. Install the APK; stand at the office and open the app.
2. Enter wife's number (with country code), tap **Grant permissions**
   (allow location "all the time" when prompted), tap **Use my current location as office**.
3. Tap **Disable battery optimization** (important on Xiaomi/Oppo/Vivo/Samsung; also allow autostart).
4. Use **Send test SMS now** once, then turn **Automation** ON.

Fallback: if nothing was sent by ~11:50, a notification offers a one-tap "Send now".
