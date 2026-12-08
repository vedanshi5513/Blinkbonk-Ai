# Implementation Notes — NeuroFocus AI

## Kya Bana (Implemented Architecture)

1. **Gradle + NDK + Manifest (`app/build.gradle.kts`, `AndroidManifest.xml`, `CMakeLists.txt`)**
   - Java 17 + C++17 NDK (`libneurofocus_native.so`) targeting SDK 35, Min SDK 29.
   - Strictly offline manifest (`CAMERA`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS` — zero `INTERNET`).
   - `noCompress += "task"` configured for `face_landmarker.task`.

2. **C++17 Signal & Gesture Engine (`app/src/main/cpp/`)**
   - Exact JNI signatures matching `NativeEngine.java` (`create`, `destroy`, `update`, `calibrate`, `getMetrics`).
   - 6-point EAR (`33,160,158,133,153,144` & `362,385,387,263,373,380`), blink state machine, inner-brow contraction blended with MediaPipe `browDownLeft/Right` blendshapes, head yaw/pitch degrees, rolling 60s PERCLOS + fatigue/focus indices.
   - Zero-touch gestures: `1` = head nod (`700ms` window), `2` = double blink (`600ms` window), both with 1500ms debounce cooldown.

3. **CameraX + MediaPipe Pipeline (`SessionService`, `FaceAnalyzer`, `FaceLandmarkerHelper`)**
   - `SessionService` runs as `foregroundServiceType="camera"` with `START_NOT_STICKY` and persistent notification (`Focus: XX%`).
   - `FaceAnalyzer` enforces 640x480 resolution selector + 30fps cap, converts `YUV_420_888` strictly in memory, and calls `imageProxy.close()` in `finally`.
   - `FaceLandmarkerHelper` uses `RunningMode.LIVE_STREAM`, `numFaces = 4`, `outputFaceBlendshapes = true`, `minFaceDetectionConfidence = 0.5f`.

4. **Overlay, Guards, Planner & Persistence**
   - `FocusPillService`: 56x56dp semi-transparent draggable pill, edge-snapping, tap-to-expand card, paused state, and `OverlayAlertView` (`Sir hilaao = Break · 2 baar blink = Snooze`).
   - `FocusScoreEngine`: Notes-making mode (`pitch 15°..45°`) suppresses false alerts; `|yaw| > 30°` or 3s missing face triggers distraction alert; `faceCount > 1` triggers red Intruder card; 3-min alert cooldown; adaptive 25/5 -> 20/7 -> 15/10 block shrinking.
   - Room (`AppDatabase`, `SessionEntity`, `SampleEntity`, `GoalEntity`) with 5-second sample downsampling and `wipeAllData()`.
   - Custom Canvas UI views (`RingScoreView`, `BarChartView`), `ShareCardRenderer` (1080x1920 PNG via `FileProvider`), `EyeYogaActivity`, `FocusDnaActivity`, `SettingsActivity`, and `OnboardingActivity`.

## Kya Adhoora / External Dependency Hai

- **`app/src/main/assets/face_landmarker.task`**: Binary model asset (~3.7 MB) repo me commit nahi kiya gaya hai. Build/run se pehle `README.md` me diye gaye official MediaPipe link se download karke `app/src/main/assets/face_landmarker.task` me rakhna zaroori hai.
- **Iris Gaze Precision in Eye-Yoga**: `EyeYogaActivity` 20s near/far/left/right orb sequence aur break counting implement karta hai; real-time iris landmark deviation (`468`/`473`) ke saath live gaze-lock scoring ko `SessionService` ke live stream listener se hook karna real-device calibration ke baad tune kiya ja sakta hai.
- **Local Gradle Build Verification**: Is web sandbox container me Android SDK/NDK installed nahi hai; GitHub Actions workflow (`.github/workflows/android.yml`) aur `FocusScoreEngineTest.java` included hain taaki CI par `./gradlew assembleDebug` verify ho sake.

## Real Device Par Test Karna Baaki Hai

1. **Low-light study room**: Infrared/dim screen light me `minFaceDetectionConfidence = 0.5` aur EAR threshold tuning.
2. **Chashma (Spectacles / Glare)**: Lens reflection ke dauraan blink detection false-positives vs `0.75 * calibratedOpenEar` threshold verification.
3. **2 log frame me (Multi-face Intruder Alert)**: `numFaces = 4` ke saath background bystander vs intentional intruder sensitivity test.
4. **1-hour thermal & battery drain**: Mid-range Snapdragon/Dimensity device par `< 12%/hr` battery target aur `< 2%` dropped frames verification.
