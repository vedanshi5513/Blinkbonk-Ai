package com.neurofocus.ai.ml;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.os.SystemClock;

import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.components.containers.Category;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker;
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult;

import java.io.IOException;
import java.util.List;

/**
 * Wraps MediaPipe Face Landmarker in LIVE_STREAM mode using the bundled local asset
 * `face_landmarker.task` (numFaces = 4, blendshapes = true, minFaceDetectionConfidence = 0.5).
 * Never downloads models over network.
 */
public final class FaceLandmarkerHelper {

    public static final String MODEL_ASSET_PATH = "face_landmarker.task";
    public static final int LANDMARKS_PER_FACE = 478;
    public static final int BLENDSHAPE_COUNT = 52;

    public interface Listener {
        void onLandmarksReady(float[] packedLandmarks, float[] blendshapes, long timestampMs);
        void onError(String message);
    }

    private FaceLandmarker faceLandmarker;
    private final Listener listener;

    public FaceLandmarkerHelper(Context context, Listener listener) {
        this.listener = listener;
        setupLandmarker(context.getApplicationContext());
    }

    public static boolean isModelAssetPresent(Context context) {
        try (AssetFileDescriptor afd = context.getAssets().openFd(MODEL_ASSET_PATH)) {
            return afd.getLength() > 0;
        } catch (IOException e) {
            return false;
        }
    }

    private void setupLandmarker(Context context) {
        if (!isModelAssetPresent(context)) {
            listener.onError("MediaPipe model missing: app/src/main/assets/" + MODEL_ASSET_PATH + " not found.");
            return;
        }
        try {
            BaseOptions baseOptions = BaseOptions.builder()
                    .setModelAssetPath(MODEL_ASSET_PATH)
                    .build();

            FaceLandmarker.FaceLandmarkerOptions options =
                    FaceLandmarker.FaceLandmarkerOptions.builder()
                            .setBaseOptions(baseOptions)
                            .setRunningMode(RunningMode.LIVE_STREAM)
                            .setNumFaces(4)
                            .setMinFaceDetectionConfidence(0.5f)
                            .setMinFacePresenceConfidence(0.5f)
                            .setMinTrackingConfidence(0.5f)
                            .setOutputFaceBlendshapes(true)
                            .setResultListener(this::handleResult)
                            .setErrorListener(err -> listener.onError("FaceLandmarker error: " + err.getMessage()))
                            .build();

            faceLandmarker = FaceLandmarker.createFromOptions(context, options);
        } catch (Exception e) {
            listener.onError("Failed to initialize FaceLandmarker: " + e.getMessage());
        }
    }

    public boolean isReady() {
        return faceLandmarker != null;
    }

    public void detectAsync(MPImage image, long frameTimestampMs) {
        if (faceLandmarker == null || image == null) {
            return;
        }
        try {
            faceLandmarker.detectAsync(image, frameTimestampMs);
        } catch (Exception e) {
            listener.onError("Inference error: " + e.getMessage());
        }
    }

    private void handleResult(FaceLandmarkerResult result, MPImage input) {
        long ts = result != null ? result.timestampMs() : SystemClock.uptimeMillis();
        if (result == null || result.faceLandmarks() == null || result.faceLandmarks().isEmpty()) {
            listener.onLandmarksReady(new float[0], new float[0], ts);
            return;
        }

        List<List<NormalizedLandmark>> faces = result.faceLandmarks();
        int faceCount = Math.min(4, faces.size());
        float[] packed = new float[faceCount * LANDMARKS_PER_FACE * 3];

        for (int f = 0; f < faceCount; f++) {
            List<NormalizedLandmark> lmList = faces.get(f);
            int limit = Math.min(LANDMARKS_PER_FACE, lmList.size());
            int faceOffset = f * LANDMARKS_PER_FACE * 3;
            for (int i = 0; i < limit; i++) {
                NormalizedLandmark lm = lmList.get(i);
                int base = faceOffset + (i * 3);
                packed[base] = lm.x();
                packed[base + 1] = lm.y();
                packed[base + 2] = lm.z();
            }
        }

        float[] blendshapes = new float[BLENDSHAPE_COUNT];
        if (result.faceBlendshapes().isPresent() && !result.faceBlendshapes().get().isEmpty()) {
            List<Category> cats = result.faceBlendshapes().get().get(0);
            int bsLimit = Math.min(BLENDSHAPE_COUNT, cats.size());
            for (int i = 0; i < bsLimit; i++) {
                blendshapes[i] = cats.get(i).score();
            }
        }

        listener.onLandmarksReady(packed, blendshapes, ts);
    }

    public void close() {
        if (faceLandmarker != null) {
            try {
                faceLandmarker.close();
            } catch (Exception ignored) {
            }
            faceLandmarker = null;
        }
    }
}
