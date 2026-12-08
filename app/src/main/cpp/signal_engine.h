#pragma once

#include <cstdint>
#include <deque>
#include <vector>

namespace neurofocus {

/**
 * Stateful per-session C++17 signal processor.
 * Tracks rolling 60s eye openness / PERCLOS, blink kinematics, head pose,
 * and zero-touch air gestures (head nod = 1, double blink = 2) under < 5ms per frame.
 */
class SignalEngine {
public:
    static constexpr int kLandmarkFloatsPerFace = 478 * 3;
    static constexpr int kMetricCount = 11;

    SignalEngine();

    void calibrate(const float* landmarks, int floatCount);

    std::vector<float> update(const float* landmarks,
                              int landmarkFloatCount,
                              const float* blendshapes,
                              int blendshapeCount,
                              int64_t timestampMs);

    std::vector<float> updateFromMlKit(float eyeOpenProb,
                                       float browTension,
                                       float headYawDeg,
                                       float headPitchDeg,
                                       int faceCount,
                                       int64_t timestampMs);

    std::vector<float> getMetrics() const;

private:
    struct FrameSample {
        int64_t timestampMs;
        float ear;
        float browTension;
        bool eyeClosed;
    };

    float calibratedOpenEar_ = 0.30f;
    float calibratedBrowRatio_ = 0.34f;
    float calibratedPitchDeg_ = 0.0f;
    bool isCalibrated_ = false;
    int calibrationFrames_ = 0;
    float earCalibSum_ = 0.0f;
    float browCalibSum_ = 0.0f;
    float pitchCalibSum_ = 0.0f;

    // Blink state machine
    bool inBlink_ = false;
    int blinkClosedFrames_ = 0;
    int64_t blinkStartMs_ = 0;
    float lastBlinkDurationMs_ = 160.0f;
    int totalBlinks_ = 0;
    int64_t lastBlinkCompletedMs_ = 0;
    std::deque<int64_t> blinkTimestampsMs_;
    int64_t lastDoubleBlinkEmitMs_ = -10000;

    // Head motion & nod gesture tracking
    float prevYawDeg_ = 0.0f;
    float prevPitchDeg_ = 0.0f;
    bool hasPrevPose_ = false;
    bool nodDownDetected_ = false;
    int64_t nodDownStartMs_ = 0;
    int64_t lastNodEmitMs_ = -10000;

    // Rolling 60s window
    std::deque<FrameSample> window60s_;

    // Latest packed metrics:
    // { ear, blinkRatePerMin, blinkDurationMs, browTension0to1,
    //   headYawDeg, headPitchDeg, faceCount, fatigueIndex0to1,
    //   focusScore0to1, gestureCode, totalBlinks }
    float metrics_[kMetricCount] = {0.30f, 0.0f, 160.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.08f, 0.92f, 0.0f, 0.0f};
};

} // namespace neurofocus
