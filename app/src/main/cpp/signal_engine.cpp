#include "signal_engine.h"
#include "ear_math.h"

#include <algorithm>
#include <cmath>

namespace neurofocus {

namespace {
constexpr int64_t kWindowMs = 60000;
constexpr int64_t kNodMaxWindowMs = 700;
constexpr int64_t kDoubleBlinkMaxWindowMs = 600;
constexpr int64_t kGestureCooldownMs = 1500;
} // namespace

SignalEngine::SignalEngine() = default;

void SignalEngine::calibrate(const float* landmarks, int floatCount) {
    if (landmarks == nullptr || floatCount < kLandmarkFloatsPerFace) {
        return;
    }
    const float ear = computeAverageEar(landmarks);
    const float brow = computeNormalizedBrowRatio(landmarks);
    float yaw = 0.0f;
    float pitch = 0.0f;
    computeHeadPoseDeg(landmarks, yaw, pitch);

    if (ear > 0.12f && ear < 0.55f) {
        calibrationFrames_++;
        earCalibSum_ += ear;
        browCalibSum_ += brow;
        pitchCalibSum_ += pitch;

        calibratedOpenEar_ = std::clamp(earCalibSum_ / static_cast<float>(calibrationFrames_), 0.18f, 0.48f);
        calibratedBrowRatio_ = std::clamp(browCalibSum_ / static_cast<float>(calibrationFrames_), 0.20f, 0.50f);
        calibratedPitchDeg_ = pitchCalibSum_ / static_cast<float>(calibrationFrames_);
        isCalibrated_ = true;
    }
}

std::vector<float> SignalEngine::updateFromMlKit(float eyeOpenProb,
                                                float browTension,
                                                float headYawDeg,
                                                float headPitchDeg,
                                                int faceCount,
                                                int64_t timestampMs) {
    if (faceCount <= 0) {
        metrics_[6] = 0.0f;
        metrics_[9] = 0.0f;
        metrics_[10] = static_cast<float>(totalBlinks_);
        return getMetrics();
    }

    float motionScore = 0.0f;
    if (hasPrevPose_) {
        float dYaw = std::fabs(headYawDeg - prevYawDeg_);
        float dPitch = std::fabs(headPitchDeg - prevPitchDeg_);
        motionScore = std::clamp((dYaw + dPitch) / 18.0f, 0.0f, 1.0f);
    }
    prevYawDeg_ = headYawDeg;
    prevPitchDeg_ = headPitchDeg;
    hasPrevPose_ = true;

    const float clampedBrow = std::clamp(browTension, 0.0f, 1.0f);
    const float openProb = eyeOpenProb >= 0.0f ? std::clamp(eyeOpenProb, 0.0f, 1.0f) : 0.85f;
    const float earProxy = 0.16f + 0.18f * openProb;
    const bool eyeClosed = openProb < 0.35f;
    const bool eyeOpen = openProb >= 0.50f;

    float gestureCode = 0.0f;

    if (eyeClosed) {
        if (!inBlink_) {
            inBlink_ = true;
            blinkClosedFrames_ = 1;
            blinkStartMs_ = timestampMs;
        } else {
            blinkClosedFrames_++;
        }
    } else if (inBlink_ && eyeOpen) {
        const int64_t durationMs = std::max<int64_t>(40, timestampMs - blinkStartMs_);
        if (blinkClosedFrames_ >= 1 && (blinkClosedFrames_ <= 10 || durationMs <= 500)) {
            lastBlinkDurationMs_ = static_cast<float>(durationMs);
            totalBlinks_++;
            lastBlinkCompletedMs_ = timestampMs;
            blinkTimestampsMs_.push_back(timestampMs);

            if (blinkTimestampsMs_.size() >= 2) {
                const int64_t prevBlink = blinkTimestampsMs_[blinkTimestampsMs_.size() - 2];
                if ((timestampMs - prevBlink) <= kDoubleBlinkMaxWindowMs &&
                    (timestampMs - lastDoubleBlinkEmitMs_) > kGestureCooldownMs) {
                    gestureCode = 2.0f;
                    lastDoubleBlinkEmitMs_ = timestampMs;
                }
            }
        }
        inBlink_ = false;
        blinkClosedFrames_ = 0;
    }

    if (!nodDownDetected_) {
        if (headPitchDeg > 14.0f && (timestampMs - lastNodEmitMs_) > kGestureCooldownMs) {
            nodDownDetected_ = true;
            nodDownStartMs_ = timestampMs;
        }
    } else {
        if ((timestampMs - nodDownStartMs_) > kNodMaxWindowMs) {
            nodDownDetected_ = false;
        } else if (headPitchDeg < 6.0f && (timestampMs - nodDownStartMs_) >= 90) {
            gestureCode = 1.0f;
            lastNodEmitMs_ = timestampMs;
            nodDownDetected_ = false;
        }
    }

    window60s_.push_back({timestampMs, earProxy, clampedBrow, eyeClosed});
    while (!window60s_.empty() && (timestampMs - window60s_.front().timestampMs) > kWindowMs) {
        window60s_.pop_front();
    }
    while (!blinkTimestampsMs_.empty() && (timestampMs - blinkTimestampsMs_.front()) > kWindowMs) {
        blinkTimestampsMs_.pop_front();
    }

    const int64_t spanMs = window60s_.size() >= 2
        ? std::max<int64_t>(8000, timestampMs - window60s_.front().timestampMs)
        : 60000;
    const float blinkRatePerMin = (static_cast<float>(blinkTimestampsMs_.size()) * 60000.0f) / static_cast<float>(spanMs);

    int closedCount = 0;
    float browSum = 0.0f;
    for (const auto& s : window60s_) {
        if (s.eyeClosed) closedCount++;
        browSum += s.browTension;
    }
    const float perclos = window60s_.empty() ? 0.0f : static_cast<float>(closedCount) / static_cast<float>(window60s_.size());
    const float avgBrowTension = window60s_.empty() ? clampedBrow : (browSum / static_cast<float>(window60s_.size()));

    const float perclosFatigue = std::clamp(perclos / 0.25f, 0.0f, 1.0f);
    const float blinkDurFatigue = std::clamp((lastBlinkDurationMs_ - 190.0f) / 220.0f, 0.0f, 1.0f);
    const float blinkRateFatigue = std::clamp((blinkRatePerMin - 24.0f) / 18.0f, 0.0f, 1.0f);
    const float fatigueIndex = std::clamp(
        0.40f * perclosFatigue + 0.25f * blinkDurFatigue + 0.15f * blinkRateFatigue + 0.20f * avgBrowTension,
        0.0f, 1.0f);

    const float yawPenalty = std::clamp((std::fabs(headYawDeg) - 25.0f) / 25.0f, 0.0f, 1.0f) * 0.40f;
    const float focusScore = std::clamp(1.0f - (0.65f * fatigueIndex + yawPenalty), 0.0f, 1.0f);

    metrics_[0] = earProxy;
    metrics_[1] = blinkRatePerMin;
    metrics_[2] = lastBlinkDurationMs_;
    metrics_[3] = std::clamp(0.75f * avgBrowTension + 0.25f * motionScore, 0.0f, 1.0f);
    metrics_[4] = headYawDeg;
    metrics_[5] = headPitchDeg;
    metrics_[6] = static_cast<float>(faceCount);
    metrics_[7] = fatigueIndex;
    metrics_[8] = focusScore;
    metrics_[9] = gestureCode;
    metrics_[10] = static_cast<float>(totalBlinks_);

    return getMetrics();
}

std::vector<float> SignalEngine::update(const float* landmarks,
                                        int landmarkFloatCount,
                                        const float* blendshapes,
                                        int blendshapeCount,
                                        int64_t timestampMs) {
    const int faceCount = (landmarks != nullptr && landmarkFloatCount >= kLandmarkFloatsPerFace)
        ? (landmarkFloatCount / kLandmarkFloatsPerFace)
        : 0;

    if (faceCount == 0) {
        metrics_[6] = 0.0f;
        metrics_[9] = 0.0f;
        metrics_[8] = std::max(0.0f, metrics_[8] * 0.95f);
        metrics_[7] = std::min(1.0f, 1.0f - metrics_[8]);
        return getMetrics();
    }

    const float ear = computeAverageEar(landmarks);
    const float browRatio = computeNormalizedBrowRatio(landmarks);
    float rawYaw = 0.0f;
    float rawPitch = 0.0f;
    computeHeadPoseDeg(landmarks, rawYaw, rawPitch);
    const float headPitchDeg = rawPitch - (isCalibrated_ ? calibratedPitchDeg_ : 0.0f);
    const float headYawDeg = rawYaw;

    const float browDropRatio = std::clamp((calibratedBrowRatio_ - browRatio) / std::max(0.05f, calibratedBrowRatio_ * 0.28f), 0.0f, 1.0f);
    float bsBrowDown = 0.0f;
    if (blendshapes != nullptr && blendshapeCount > 2) {
        bsBrowDown = 0.5f * (blendshapes[1] + blendshapes[2]);
    }
    const float browTension = std::clamp(0.55f * bsBrowDown + 0.45f * browDropRatio, 0.0f, 1.0f);

    const float closeThreshold = calibratedOpenEar_ * 0.75f;
    const float openThreshold = calibratedOpenEar_ * 0.78f;
    const bool eyeClosed = ear < closeThreshold;

    float gestureCode = 0.0f;

    if (eyeClosed) {
        if (!inBlink_) {
            inBlink_ = true;
            blinkClosedFrames_ = 1;
            blinkStartMs_ = timestampMs;
        } else {
            blinkClosedFrames_++;
        }
    } else if (inBlink_ && ear >= openThreshold) {
        const int64_t durationMs = std::max<int64_t>(33, timestampMs - blinkStartMs_);
        if (blinkClosedFrames_ >= 1 && (blinkClosedFrames_ <= 8 || durationMs <= 450)) {
            lastBlinkDurationMs_ = static_cast<float>(durationMs);
            totalBlinks_++;
            lastBlinkCompletedMs_ = timestampMs;
            blinkTimestampsMs_.push_back(timestampMs);

            if (blinkTimestampsMs_.size() >= 2) {
                const int64_t prevBlink = blinkTimestampsMs_[blinkTimestampsMs_.size() - 2];
                if ((timestampMs - prevBlink) <= kDoubleBlinkMaxWindowMs &&
                    (timestampMs - lastDoubleBlinkEmitMs_) > kGestureCooldownMs) {
                    gestureCode = 2.0f;
                    lastDoubleBlinkEmitMs_ = timestampMs;
                }
            }
        }
        inBlink_ = false;
        blinkClosedFrames_ = 0;
    }

    if (!nodDownDetected_) {
        if (headPitchDeg > 14.0f && (timestampMs - lastNodEmitMs_) > kGestureCooldownMs) {
            nodDownDetected_ = true;
            nodDownStartMs_ = timestampMs;
        }
    } else {
        if ((timestampMs - nodDownStartMs_) > kNodMaxWindowMs) {
            nodDownDetected_ = false;
        } else if (headPitchDeg < 6.0f && (timestampMs - nodDownStartMs_) >= 90) {
            gestureCode = 1.0f;
            lastNodEmitMs_ = timestampMs;
            nodDownDetected_ = false;
        }
    }

    window60s_.push_back({timestampMs, ear, browTension, eyeClosed});
    while (!window60s_.empty() && (timestampMs - window60s_.front().timestampMs) > kWindowMs) {
        window60s_.pop_front();
    }
    while (!blinkTimestampsMs_.empty() && (timestampMs - blinkTimestampsMs_.front()) > kWindowMs) {
        blinkTimestampsMs_.pop_front();
    }

    const int64_t spanMs = window60s_.size() >= 2
        ? std::max<int64_t>(5000, timestampMs - window60s_.front().timestampMs)
        : 60000;
    const float blinkRatePerMin = (static_cast<float>(blinkTimestampsMs_.size()) * 60000.0f) / static_cast<float>(spanMs);

    int closedCount = 0;
    float browSum = 0.0f;
    for (const auto& s : window60s_) {
        if (s.eyeClosed) closedCount++;
        browSum += s.browTension;
    }
    const float perclos = window60s_.empty() ? 0.0f : static_cast<float>(closedCount) / static_cast<float>(window60s_.size());
    const float avgBrowTension = window60s_.empty() ? browTension : (browSum / static_cast<float>(window60s_.size()));

    const float perclosFatigue = std::clamp(perclos / 0.25f, 0.0f, 1.0f);
    const float blinkDurFatigue = std::clamp((lastBlinkDurationMs_ - 180.0f) / 220.0f, 0.0f, 1.0f);
    const float blinkRateFatigue = std::clamp((blinkRatePerMin - 20.0f) / 18.0f, 0.0f, 1.0f);
    const float fatigueIndex = std::clamp(
        0.40f * perclosFatigue + 0.25f * blinkDurFatigue + 0.15f * blinkRateFatigue + 0.20f * avgBrowTension,
        0.0f, 1.0f);

    const float yawPenalty = std::clamp((std::fabs(headYawDeg) - 22.0f) / 25.0f, 0.0f, 1.0f) * 0.45f;
    const float focusScore = std::clamp(1.0f - (0.75f * fatigueIndex + yawPenalty), 0.0f, 1.0f);

    metrics_[0] = ear;
    metrics_[1] = blinkRatePerMin;
    metrics_[2] = lastBlinkDurationMs_;
    metrics_[3] = avgBrowTension;
    metrics_[4] = headYawDeg;
    metrics_[5] = headPitchDeg;
    metrics_[6] = static_cast<float>(faceCount);
    metrics_[7] = fatigueIndex;
    metrics_[8] = focusScore;
    metrics_[9] = gestureCode;
    metrics_[10] = static_cast<float>(totalBlinks_);

    return getMetrics();
}

std::vector<float> SignalEngine::getMetrics() const {
    return std::vector<float>(metrics_, metrics_ + kMetricCount);
}

} // namespace neurofocus
