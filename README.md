# NeuroFocus AI (100% Offline Android App)

**NeuroFocus AI** ek 100% offline, on-device cognitive fatigue aur focus tracker Android app hai jo Java 17, C++17 NDK, CameraX, aur MediaPipe Face Landmarker use karta hai.

- **Zero Server / Zero Internet:** `AndroidManifest.xml` me `INTERNET` permission bilkul nahi hai.
- **Zero Video/Photo Storage:** CameraX `YUV_420_888` frames sirf RAM me process hote hain aur turant `close()` ho jaate hain.
- **Zero Face Storage:** Room database sirf numeric features (`EAR`, `blinkRate`, `browTension`, `yaw`, `pitch`, `faceCount`, `focusScore`) store karta hai.

---

## 1. MediaPipe Model Download (Mandatory Step)

Model file size (~3.7 MB) aur offline asset policy ki wajah se `face_landmarker.task` ko manually download karke assets me rakhna hoga:

1. Official MediaPipe Face Landmarker page kholein:  
   https://ai.google.dev/edge/mediapipe/solutions/vision/face_landmarker#models
2. **FaceLandmarker (float16)** model bundle (`face_landmarker.task`) download karein:  
   Direct link: https://storage.googleapis.com/mediapipe-models/face_landmarker/face_landmarker/float16/1/face_landmarker.task
3. File ko yahan save karein:  
   `app/src/main/assets/face_landmarker.task`

---

## 2. Android Studio me Kaise Kholein

1. Android Studio Ladybug / Meerkat (ya newer) open karein.
2. **File -> Open** par click karke repo root folder select karein (`settings.gradle.kts` jahan hai).
3. **SDK Manager** me verify karein ki **Android SDK 35**, **NDK (Side by side)**, aur **CMake 3.22.1** installed hain.
4. Gradle sync complete hone dein, phir **Run 'app'** dabayein (physical Android 10+ device par front camera test ke liye best hai).

---

## 3. Command Line se Debug APK Banayein

```bash
# Optional: agar gradlew missing ho to Gradle 8.10.2 se generate karein
gradle wrapper --gradle-version 8.10.2

# Unit tests + Debug APK build
./gradlew testDebugUnitTest assembleDebug
```

Output APK milega:  
`app/build/outputs/apk/debug/app-debug.apk`
