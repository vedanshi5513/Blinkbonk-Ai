package com.neurofocus.ai.ml;

import android.content.Context;
import android.os.SystemClock;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.util.List;

/**
 * Bundled Google ML Kit Face Detection helper (zero external .task asset required).
 * Detects face count, eye-open probabilities for blink detection, and head Euler angles
 * completely on-device in RAM.
 */
public final class FaceLandmarkerHelper {

    public interface Listener {
        void onFaceMetricsReady(int faceCount,
                                float eyeOpenProbability,
                                float headYawDeg,
                                float headPitchDeg,
                                long timestampMs);
        void onError(String message);
    }

    public interface CompletionCallback {
        void onComplete();
    }

    private FaceDetector faceDetector;
    private final Listener listener;

    public FaceLandmarkerHelper(Context context, Listener listener) {
        this.listener = listener;
        setupDetector();
    }

    /**
     * ML Kit bundles its face model inside the APK/Play Services module; no .task file needed.
     */
    public static boolean isModelAssetPresent(Context context) {
        return true;
    }

    private void setupDetector() {
        try {
            FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                    .enableTracking()
                    .build();
            faceDetector = FaceDetection.getClient(options);
        } catch (Exception e) {
            listener.onError("Failed to initialize ML Kit FaceDetector: " + e.getMessage());
        }
    }

    public boolean isReady() {
        return faceDetector != null;
    }

    public void processImage(@NonNull InputImage image,
                             long frameTimestampMs,
                             @NonNull CompletionCallback onComplete) {
        if (faceDetector == null) {
            onComplete.onComplete();
            return;
        }
        faceDetector.process(image)
                .addOnSuccessListener(faces -> handleFaces(faces, frameTimestampMs))
                .addOnFailureListener(e -> listener.onError("Face detection error: " + e.getMessage()))
                .addOnCompleteListener(task -> onComplete.onComplete());
    }

    private void handleFaces(List<Face> faces, long ts) {
        if (faces == null || faces.isEmpty()) {
            listener.onFaceMetricsReady(0, -1f, 0f, 0f, ts > 0 ? ts : SystemClock.uptimeMillis());
            return;
        }

        Face primary = faces.get(0);
        Float leftOpen = primary.getLeftEyeOpenProbability();
        Float rightOpen = primary.getRightEyeOpenProbability();

        float eyeOpen = -1f;
        if (leftOpen != null && rightOpen != null && leftOpen >= 0f && rightOpen >= 0f) {
            eyeOpen = 0.5f * (leftOpen + rightOpen);
        } else if (leftOpen != null && leftOpen >= 0f) {
            eyeOpen = leftOpen;
        } else if (rightOpen != null && rightOpen >= 0f) {
            eyeOpen = rightOpen;
        }

        float yawDeg = primary.getHeadEulerAngleY();
        float pitchDeg = -primary.getHeadEulerAngleX(); // +pitch = looking down

        listener.onFaceMetricsReady(faces.size(), eyeOpen, yawDeg, pitchDeg, ts);
    }

    public void close() {
        if (faceDetector != null) {
            try {
                faceDetector.close();
            } catch (Exception ignored) {
            }
            faceDetector = null;
        }
    }
}
