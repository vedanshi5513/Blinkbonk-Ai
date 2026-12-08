# Blinkbonk AI — Offline Focus & Fatigue Tracker

**Blinkbonk AI** is a 100% offline, on-device cognitive fatigue and focus tracker for Android built with Java 17, C++17 NDK, CameraX, and bundled Google ML Kit Face Detection.

- **Zero Server / Zero Internet:** `AndroidManifest.xml` does not request `INTERNET` permission.
- **Zero Extra Model Downloads:** Uses `com.google.mlkit:face-detection` directly—no `.task` file needed.
- **Zero Video or Photo Storage:** CameraX `YUV_420_888` frames are analyzed in RAM and closed immediately.
- **Zero Face Storage:** Room stores only numeric metrics (`EAR`, `blinkRate`, `browTension`, `yaw`, `pitch`, `faceCount`, `focusScore`).

---

## 1. Open in Android Studio

1. Open Android Studio (Ladybug or newer).
2. Choose **File -> Open** and select the root folder containing `settings.gradle.kts`.
3. Confirm **Android SDK 35**, **NDK 27.0.12077973**, and **CMake 3.22.1** are installed in **SDK Manager**.
4. Sync Gradle and run the app on a physical Android 10+ device.

---

## 2. Build a Debug APK from Command Line

```bash
chmod +x gradlew
./gradlew testDebugUnitTest assembleDebug
```

Generated APK path:  
`app/build/outputs/apk/debug/app-debug.apk`
