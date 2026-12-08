package com.neurofocus.ai.camera;

import android.media.Image;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;

import com.google.mlkit.vision.common.InputImage;
import com.neurofocus.ai.ml.FaceLandmarkerHelper;

/**
 * CameraX ImageAnalysis.Analyzer wrapping YUV_420_888 front-camera frames directly
 * into ML Kit InputImage in RAM and closing every ImageProxy immediately on completion.
 * Zero video or photos are ever written to disk.
 */
public final class FaceAnalyzer implements ImageAnalysis.Analyzer {

    private final FaceLandmarkerHelper faceHelper;
    private long lastSubmittedMs = 0L;

    public FaceAnalyzer(FaceLandmarkerHelper faceHelper) {
        this.faceHelper = faceHelper;
    }

    @Override
    @OptIn(markerClass = ExperimentalGetImage.class)
    public void analyze(@NonNull ImageProxy imageProxy) {
        if (!faceHelper.isReady()) {
            imageProxy.close();
            return;
        }

        long nowMs = SystemClock.uptimeMillis();
        // ~15-30fps pacing for smooth blink capture with low battery draw
        if (nowMs - lastSubmittedMs < 33L) {
            imageProxy.close();
            return;
        }

        Image mediaImage = imageProxy.getImage();
        if (mediaImage == null) {
            imageProxy.close();
            return;
        }

        lastSubmittedMs = nowMs;
        InputImage inputImage = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.getImageInfo().getRotationDegrees()
        );
        faceHelper.processImage(inputImage, nowMs, imageProxy::close);
    }
}
