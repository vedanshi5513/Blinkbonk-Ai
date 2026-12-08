package com.neurofocus.ai.nativebridge;

/**
 * JNI bridge to the C++17 on-device signal engine (libneurofocus_native.so).
 * Computes EAR, blink rate/duration, brow tension, head pose, fatigue/focus indices,
 * and zero-touch gestures in < 5ms per frame without storing frames or faces.
 */
public final class NativeEngine {

    static {
        System.loadLibrary("neurofocus_native");
    }

    private NativeEngine() {}

    public static native long create();

    public static native void destroy(long h);

    /**
     * Updates the signal engine with landmark and motion scores.
     *
     * @return float[11] = { ear, blinkRatePerMin, blinkDurationMs, motionOrBrow0to1,
     *                       headYawDeg, headPitchDeg, faceCount, fatigueIndex0to1,
     *                       focusScore0to1, gestureCode, totalBlinks }
     */
    public static native float[] update(
            long h,
            float[] landmarks,
            float[] blendshapes,
            long timestampMs
    );

    public static native float[] updateFromMlKit(
            long h,
            float eyeOpenProb,
            float browTension,
            float headYawDeg,
            float headPitchDeg,
            int faceCount,
            long timestampMs
    );

    public static native void calibrate(long h, float[] landmarks);

    public static native float[] getMetrics(long h);
}
