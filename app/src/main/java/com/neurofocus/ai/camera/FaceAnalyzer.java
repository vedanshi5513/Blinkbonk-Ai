package com.neurofocus.ai.camera;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;

import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.neurofocus.ai.ml.FaceLandmarkerHelper;

import java.nio.ByteBuffer;

/**
 * CameraX ImageAnalysis.Analyzer converting YUV_420_888 front-camera frames strictly in RAM
 * to MediaPipe MPImage without ever writing frames or bitmaps to disk/cache.
 */
public final class FaceAnalyzer implements ImageAnalysis.Analyzer {

    private final FaceLandmarkerHelper landmarkerHelper;
    private Bitmap rgbBuffer;
    private int[] argbScratch;
    private long lastSubmittedMs = 0L;

    public FaceAnalyzer(FaceLandmarkerHelper landmarkerHelper) {
        this.landmarkerHelper = landmarkerHelper;
    }

    @Override
    public void analyze(@NonNull ImageProxy imageProxy) {
        try {
            if (!landmarkerHelper.isReady()) {
                return;
            }
            long nowMs = SystemClock.uptimeMillis();
            // Enforce <= 30fps cap (33ms spacing) for battery budget (<12%/hr)
            if (nowMs - lastSubmittedMs < 30L) {
                return;
            }
            lastSubmittedMs = nowMs;

            Bitmap frame = yuv420ToUprightBitmap(imageProxy);
            if (frame != null) {
                MPImage mpImage = new BitmapImageBuilder(frame).build();
                landmarkerHelper.detectAsync(mpImage, nowMs);
            }
        } finally {
            imageProxy.close();
        }
    }

    private Bitmap yuv420ToUprightBitmap(ImageProxy image) {
        int width = image.getWidth();
        int height = image.getHeight();
        ImageProxy.PlaneProxy[] planes = image.getPlanes();
        if (planes.length < 3) {
            return null;
        }

        if (argbScratch == null || argbScratch.length != width * height) {
            argbScratch = new int[width * height];
        }
        if (rgbBuffer == null || rgbBuffer.getWidth() != width || rgbBuffer.getHeight() != height) {
            rgbBuffer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        }

        ByteBuffer yBuf = planes[0].getBuffer();
        ByteBuffer uBuf = planes[1].getBuffer();
        ByteBuffer vBuf = planes[2].getBuffer();

        int yRowStride = planes[0].getRowStride();
        int uvRowStride = planes[1].getRowStride();
        int uvPixelStride = planes[1].getPixelStride();

        for (int row = 0; row < height; row++) {
            int yRowOffset = row * yRowStride;
            int uvRowOffset = (row >> 1) * uvRowStride;
            for (int col = 0; col < width; col++) {
                int y = (yBuf.get(yRowOffset + col) & 0xFF);
                int uvIndex = uvRowOffset + (col >> 1) * uvPixelStride;
                int u = (uBuf.get(uvIndex) & 0xFF) - 128;
                int v = (vBuf.get(uvIndex) & 0xFF) - 128;

                int r = clampByte(y + ((1436 * v) >> 10));
                int g = clampByte(y - ((352 * u + 731 * v) >> 10));
                int b = clampByte(y + ((1815 * u) >> 10));
                argbScratch[row * width + col] = (0xFF << 24) | (r << 16) | (g << 8) | b;
            }
        }

        rgbBuffer.setPixels(argbScratch, 0, width, 0, 0, width, height);

        int rotation = image.getImageInfo().getRotationDegrees();
        if (rotation == 0) {
            return rgbBuffer;
        }
        Matrix m = new Matrix();
        m.postRotate(rotation);
        // Mirror horizontally for front camera consistency
        m.postScale(-1f, 1f, width / 2f, height / 2f);
        return Bitmap.createBitmap(rgbBuffer, 0, 0, width, height, m, false);
    }

    private static int clampByte(int value) {
        return value < 0 ? 0 : Math.min(255, value);
    }
}
