# Implementation Notes — Blinkbonk AI

## Implemented Architecture

1. **Gradle, NDK & Manifest (`app/build.gradle.kts`, `AndroidManifest.xml`, `CMakeLists.txt`)**
   - Java 17 + C++17 NDK (`libneurofocus_native.so`) targeting SDK 35, Min SDK 29.
   - Strictly offline manifest (`CAMERA`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS` — zero `INTERNET`).
   - `noCompress += "task"` configured for `face_landmarker.task`.

2. **C++17 Signal & Gesture Engine (`app/src/main/cpp/`)**
   - Exact JNI signatures matching `NativeEngine.java` (`create`, `destroy`, `update`, `calibrate`, `getMetrics`).
   - 6-point EAR (`33,160,158,133,153,144` & `362,385,387,263,373,380`), blink state machine, inner-brow contraction blended with MediaPipe `browDownLeft/Right` blendshapes, head yaw/pitch degrees, and rolling 60s PERCLOS + fatigue/focus indices.
   - Zero-touch gestures: `1` = head nod (`700ms` window), `2` = double blink (`600ms` window), both with 1500ms debounce cooldown.

3. **CameraX + MediaPipe Pipeline (`SessionService`, `FaceAnalyzer`, `FaceLandmarkerHelper`)**
   - `SessionService` runs as `foregroundServiceType="camera"` with `START_NOT_STICKY` and persistent notification (`Focus: XX%`).
   - `FaceAnalyzer` enforces 640x480 resolution selector + 30fps cap, converts `YUV_420_888` strictly in memory, and calls `imageProxy.close()` in `finally`.
   - `FaceLandmarkerHelper` uses `RunningMode.LIVE_STREAM`, `numFaces = 4`, `outputFaceBlendshapes = true`, `minFaceDetectionConfidence = 0.5f`.

4. **Overlay, Guards, Planner & Persistence**
   - `FocusPillService`: 56x56dp semi-transparent draggable pill, edge-snapping, tap-to-expand card, paused state, and `OverlayAlertView` (`Nod head = Break · Double blink = Snooze`).
   - `FocusScoreEngine`: Notes-making mode (`pitch 15°..45°`) suppresses false alerts; `|yaw| > 30°` or 3s missing face triggers distraction alert; `faceCount > 1` triggers red multi-face alert; 3-min alert cooldown; adaptive 25/5 -> 20/7 -> 15/10 block shrinking.
   - Room (`AppDatabase`, `SessionEntity`, `SampleEntity`, `GoalEntity`) with 5-second sample downsampling and `wipeAllData()`.
   - Custom Canvas UI views (`RingScoreView`, `BarChartView`), `ShareCardRenderer` (1080x1920 PNG via `FileProvider`), `EyeYogaActivity`, `FocusDnaActivity`, `SettingsActivity`, and `OnboardingActivity`.

## External Asset & Build Notes

- **`app/src/main/assets/face_landmarker.task`**: The ~3.7 MB binary model file is not bundled in source control. Download it from the official MediaPipe link in `README.md` before building the APK.
- **Eye-Yoga Iris Tracking**: `EyeYogaActivity` runs the 20s near/far/left/right orb sequence and break logging; real-time iris landmark deviation (`468`/`473`) can be fine-tuned during device testing.
- **CI Verification**: GitHub Actions workflow (`.github/workflows/android.yml`) and `FocusScoreEngineTest.java` verify unit tests, zero `INTERNET` permission, and `./gradlew assembleDebug`.

## Remaining Real-Device Verification

1. **Low-light study environments**: Validate `minFaceDetectionConfidence = 0.5` and EAR stability under dim lighting.
2. **Eyeglasses / lens glare**: Verify blink threshold (`0.75 * calibratedOpenEar`) against specular reflections.
3. **Multiple people in frame**: Tune bystander vs multi-face alert sensitivity with `numFaces = 4`.
4. **1-hour thermal & battery drain**: Confirm `< 12%/hr` battery usage and `< 2%` dropped frames on mid-range devices.
