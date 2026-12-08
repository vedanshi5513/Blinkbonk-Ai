# Implementation Notes — Blinkbonk AI

## Implemented Architecture

1. **Gradle, NDK & Manifest (`app/build.gradle.kts`, `AndroidManifest.xml`, `CMakeLists.txt`)**
   - Java 17 + C++17 NDK (`libneurofocus_native.so`) targeting SDK 35, Min SDK 29, pinned `ndkVersion = "27.0.12077973"`.
   - Strictly offline manifest (`CAMERA`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CAMERA`, `SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS` — zero `INTERNET`).

2. **C++17 Signal & Gesture Engine (`app/src/main/cpp/`)**
   - Exact JNI signatures matching `NativeEngine.java` (`create`, `destroy`, `update`, `updateFromMlKit`, `calibrate`, `getMetrics`).
   - Computes rolling 60s PERCLOS, blink count, blink rate (/min), blink duration, head yaw/pitch focus penalty, and zero-touch gestures in `< 1ms` per frame.

3. **CameraX + Bundled ML Kit Face Detection (`SessionService`, `FaceAnalyzer`, `FaceLandmarkerHelper`)**
   - `SessionService` runs as `foregroundServiceType="camera"` with `START_NOT_STICKY` and broadcasts live Focus %, Blink Rate (/min), and face presence to `MainActivity`.
   - `FaceAnalyzer` enforces 640x480 resolution selector + <=30fps cap, wraps `ImageProxy` into `InputImage.fromMediaImage(...)` in RAM, and closes every frame immediately.
   - `FaceLandmarkerHelper` uses bundled `com.google.mlkit:face-detection:16.1.7` (`PERFORMANCE_MODE_FAST`, `CLASSIFICATION_MODE_ALL`) with zero `.task` file dependency.

4. **Pastel Lavender UI & Local Storage**
   - `MainActivity`, `TeddyBearClockView`, `RingScoreView`, and `BarChartView` implement the `#E8E0F5` pastel lavender UI with winking teddy bear holding a focus clock, purple progress ring, 3 stat cards (`Focus`, `Sessions`, `Blink Rate`), rounded `Start Session` button, and `Home / Stats / Settings` bottom navigation.
   - Room (`AppDatabase`, `SessionEntity`, `SampleEntity`, `GoalEntity`) persists local session metrics and provides atomic `wipeAllData()`.
