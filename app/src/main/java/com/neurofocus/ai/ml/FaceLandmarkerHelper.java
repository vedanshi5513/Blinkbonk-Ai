package com.neurofocus.ai.ml;

import android.content.Context;
import android.graphics.PointF;
import android.os.SystemClock;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.face.FaceLandmark;

import java.util.List;

/**
 * Bundled Google ML Kit Face Detection helper (zero external .task asset required).
 * Tracks face count (multi-face guard), eye-open probabilities (blink detection),
 * forehead/brow tension proxy (cognitive load), and head Euler angles (pitch/yaw).
 */
public final class FaceLandmarkerHelper {

    public interface Listener {
        void onFaceMetricsReady(int faceCount,
                                float eyeOpenProbability,
                                float browTension0to1,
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

    public static boolean isModelAssetPresent(Context context) {
        return true;
    }

    private void setupDetector() {
        try {
            FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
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
            listener.onFaceMetricsReady(0, -1f, 0f, 0f, 0f, ts > 0 ? ts : SystemClock.uptimeMillis());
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

        float browTension = estimateBrowTension(primary, eyeOpen);
        float yawDeg = primary.getHeadEulerAngleY();
        float pitchDeg = -primary.getHeadEulerAngleX(); // +pitch = looking down

        listener.onFaceMetricsReady(faces.size(), eyeOpen, browTension, yawDeg, pitchDeg, ts);
    }

    /**
     * Estimates brow / forehead tension from eye-narrowing squint + lack of smile
     * combined with eye-to-nose geometry compression when furrowed.
     */
    private float estimateBrowTension(Face face, float eyeOpen) {
        float smile = face.getSmilingProbability() != null ? Math.max(0f, face.getSmilingProbability()) : 0.1f;
        float squint = (eyeOpen >= 0f && eyeOpen < 0.78f && eyeOpen > 0.25f)
                ? Math.min(1f, (0.78f - eyeOpen) / 0.45f)
                : 0f;

        float geomRatio = 0.2f;
        FaceLandmark leftEye = face.getLandmark(FaceLandmark.LEFT_EYE);
        FaceLandmark rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE);
        FaceLandmark nose = face.getLandmark(FaceLandmark.NOSE_BASE);
        if (leftEye != null && rightEye != null && nose != null) {
            PointF le = leftEye.getPosition();
            PointF re = rightEye.getPosition();
            PointF ns = nose.getPosition();
            float interOcular = (float) Math.hypot(re.x - le.x, re.y - le.y);
            float midY = 0.5f * (le.y + re.y);
            float eyeToNose = Math.max(1f, ns.y - midY);
            if (interOcular > 8f) {
                float ratio = eyeToNose / interOcular;
                // Furrowing compresses upper mid-face ratio slightly below ~0.58
                geomRatio = Math.max(0f, Math.min(1f, (0.60f - ratio) / 0.18f));
            }
        }

        float nonSmile = Math.max(0.2f, 1.0f - smile);
        float combined = (0.55f * squint + 0.45f * geomRatio) * nonSmile;
        return Math.max(0f, Math.min(1f, combined));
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
