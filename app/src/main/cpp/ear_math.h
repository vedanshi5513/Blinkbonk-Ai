#pragma once

#include <cmath>
#include <algorithm>

namespace neurofocus {

/**
 * Pure geometric helpers for Eye Aspect Ratio (EAR), brow tension, and 3D-ratio head pose
 * over MediaPipe's 478 normalized face landmarks (x, y, z).
 */
struct Point3 {
    float x;
    float y;
    float z;
};

inline Point3 getLandmark(const float* lm, int index) {
    const int base = index * 3;
    return {lm[base], lm[base + 1], lm[base + 2]};
}

inline float dist2D(const Point3& a, const Point3& b) {
    const float dx = a.x - b.x;
    const float dy = a.y - b.y;
    return std::sqrt(dx * dx + dy * dy);
}

/**
 * Computes 6-point Eye Aspect Ratio:
 *   EAR = (|p2 - p6| + |p3 - p5|) / (2 * |p1 - p4|)
 */
inline float computeEyeEar(const float* lm,
                           int p1, int p2, int p3,
                           int p4, int p5, int p6) {
    const Point3 pt1 = getLandmark(lm, p1);
    const Point3 pt2 = getLandmark(lm, p2);
    const Point3 pt3 = getLandmark(lm, p3);
    const Point3 pt4 = getLandmark(lm, p4);
    const Point3 pt5 = getLandmark(lm, p5);
    const Point3 pt6 = getLandmark(lm, p6);

    const float v1 = dist2D(pt2, pt6);
    const float v2 = dist2D(pt3, pt5);
    const float h = dist2D(pt1, pt4);
    if (h < 1e-5f) {
        return 0.0f;
    }
    return (v1 + v2) / (2.0f * h);
}

inline float computeAverageEar(const float* lm) {
    // Left eye indices: 33, 160, 158, 133, 153, 144
    const float leftEar = computeEyeEar(lm, 33, 160, 158, 133, 153, 144);
    // Right eye indices: 362, 385, 387, 263, 373, 380
    const float rightEar = computeEyeEar(lm, 362, 385, 387, 263, 373, 380);
    return 0.5f * (leftEar + rightEar);
}

/**
 * Computes normalized inner-brow distance divided by inter-ocular width (33 <-> 263)
 * so head distance from camera cancels out.
 */
inline float computeNormalizedBrowRatio(const float* lm) {
    const Point3 leftOuter = getLandmark(lm, 33);
    const Point3 rightOuter = getLandmark(lm, 263);
    const float eyeSpan = dist2D(leftOuter, rightOuter);
    if (eyeSpan < 1e-5f) {
        return 0.35f;
    }
    const Point3 leftInnerBrow = getLandmark(lm, 107);
    const Point3 rightInnerBrow = getLandmark(lm, 336);
    return dist2D(leftInnerBrow, rightInnerBrow) / eyeSpan;
}

/**
 * Estimates head yaw and pitch (in degrees) from symmetric facial anchor landmarks.
 * Positive pitch = chin/head tilted downward (e.g. making notes).
 * Positive/negative yaw = head turned left/right away from screen.
 */
inline void computeHeadPoseDeg(const float* lm, float& outYawDeg, float& outPitchDeg) {
    const Point3 noseTip = getLandmark(lm, 1);
    const Point3 leftCheek = getLandmark(lm, 234);
    const Point3 rightCheek = getLandmark(lm, 454);
    const Point3 forehead = getLandmark(lm, 10);
    const Point3 chin = getLandmark(lm, 152);

    const float cheekMidX = 0.5f * (leftCheek.x + rightCheek.x);
    const float faceWidth = std::max(1e-4f, std::fabs(rightCheek.x - leftCheek.x));
    const float yawRatio = (noseTip.x - cheekMidX) / (0.5f * faceWidth);
    outYawDeg = std::clamp(yawRatio * 55.0f, -75.0f, 75.0f);

    const float faceHeight = std::max(1e-4f, std::fabs(chin.y - forehead.y));
    const float verticalMidY = forehead.y + 0.52f * (chin.y - forehead.y);
    // When looking down, nose tip moves lower (larger y) relative to forehead/chin midpoint
    const float pitchRatio = (noseTip.y - verticalMidY) / (0.5f * faceHeight);
    outPitchDeg = std::clamp(pitchRatio * 65.0f, -60.0f, 65.0f);
}

} // namespace neurofocus
