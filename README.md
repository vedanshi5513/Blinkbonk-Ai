# Blinkbonk AI — Offline Focus & Fatigue Tracker

**Blinkbonk AI** is a 100% offline, on-device cognitive fatigue and focus tracker for Android built with Java 17, C++17 NDK, CameraX, and MediaPipe Face Landmarker.

- **Zero Server / Zero Internet:** `AndroidManifest.xml` does not request `INTERNET` permission.
- **Zero Video or Photo Storage:** CameraX `YUV_420_888` frames are analyzed in RAM and closed immediately.
- **Zero Face Storage:** Room stores only numeric metrics (`EAR`, `blinkRate`, `browTension`, `yaw`, `pitch`, `faceCount`, `focusScore`).

---

## 1. Download the MediaPipe Model Asset

Place `face_landmarker.task` (~3.7 MB) in local assets before building:

1. Open the official MediaPipe Face Landmarker models page:  
   https://ai.google.dev/edge/mediapipe/solutions/vision/face_landmarker#models
2. Download the **FaceLandmarker (float16)** bundle (`face_landmarker.task`):  
   https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/1/face_landmarker.task
3. Save the file to:  
   `app/src/main/assets/face_landmarker.task`

---

## 2. Open in Android Studio

1. Open Android Studio (Ladybug or newer).
2. Choose **File -> Open** and select the root folder containing `settings.gradle.kts`.
3. Confirm **Android SDK 35**, **NDK (Side by side)**, and **CMake 3.22.1** are installed in **SDK Manager**.
4. Sync Gradle and run the app on a physical Android 10+ device.

---

## 3. Build a Debug APK from Command Line

```bash
gradle wrapper --gradle-version 8.10.2
./gradlew testDebugUnitTest assembleDebug
```

Generated APK path:  
`app/build/outputs/apk/debug/app-debug.apk`
