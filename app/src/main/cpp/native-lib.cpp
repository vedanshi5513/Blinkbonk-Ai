#include <jni.h>
#include <cstdint>
#include <vector>
#include "signal_engine.h"

using neurofocus::SignalEngine;

namespace {
jfloatArray toJFloatArray(JNIEnv* env, const std::vector<float>& vec) {
    jfloatArray out = env->NewFloatArray(static_cast<jsize>(vec.size()));
    if (out != nullptr && !vec.empty()) {
        env->SetFloatArrayRegion(out, 0, static_cast<jsize>(vec.size()), vec.data());
    }
    return out;
}
} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_neurofocus_ai_nativebridge_NativeEngine_create(JNIEnv* /*env*/, jclass /*clazz*/) {
    auto* engine = new SignalEngine();
    return reinterpret_cast<jlong>(engine);
}

JNIEXPORT void JNICALL
Java_com_neurofocus_ai_nativebridge_NativeEngine_destroy(JNIEnv* /*env*/, jclass /*clazz*/, jlong handle) {
    auto* engine = reinterpret_cast<SignalEngine*>(handle);
    delete engine;
}

JNIEXPORT jfloatArray JNICALL
Java_com_neurofocus_ai_nativebridge_NativeEngine_update(JNIEnv* env,
                                                        jclass /*clazz*/,
                                                        jlong handle,
                                                        jfloatArray landmarks,
                                                        jfloatArray blendshapes,
                                                        jlong timestampMs) {
    auto* engine = reinterpret_cast<SignalEngine*>(handle);
    if (engine == nullptr) {
        return toJFloatArray(env, std::vector<float>(SignalEngine::kMetricCount, 0.0f));
    }

    jfloat* lmPtr = nullptr;
    jsize lmLen = 0;
    if (landmarks != nullptr) {
        lmLen = env->GetArrayLength(landmarks);
        lmPtr = env->GetFloatArrayElements(landmarks, nullptr);
    }

    jfloat* bsPtr = nullptr;
    jsize bsLen = 0;
    if (blendshapes != nullptr) {
        bsLen = env->GetArrayLength(blendshapes);
        bsPtr = env->GetFloatArrayElements(blendshapes, nullptr);
    }

    const std::vector<float> result = engine->update(
        lmPtr, static_cast<int>(lmLen),
        bsPtr, static_cast<int>(bsLen),
        static_cast<int64_t>(timestampMs));

    if (lmPtr != nullptr) {
        env->ReleaseFloatArrayElements(landmarks, lmPtr, JNI_ABORT);
    }
    if (bsPtr != nullptr) {
        env->ReleaseFloatArrayElements(blendshapes, bsPtr, JNI_ABORT);
    }

    return toJFloatArray(env, result);
}

JNIEXPORT jfloatArray JNICALL
Java_com_neurofocus_ai_nativebridge_NativeEngine_updateFromMlKit(JNIEnv* env,
                                                                 jclass /*clazz*/,
                                                                 jlong handle,
                                                                 jfloat eyeOpenProb,
                                                                 jfloat browTension,
                                                                 jfloat headYawDeg,
                                                                 jfloat headPitchDeg,
                                                                 jint faceCount,
                                                                 jlong timestampMs) {
    auto* engine = reinterpret_cast<SignalEngine*>(handle);
    if (engine == nullptr) {
        return toJFloatArray(env, std::vector<float>(SignalEngine::kMetricCount, 0.0f));
    }
    return toJFloatArray(env, engine->updateFromMlKit(
        static_cast<float>(eyeOpenProb),
        static_cast<float>(browTension),
        static_cast<float>(headYawDeg),
        static_cast<float>(headPitchDeg),
        static_cast<int>(faceCount),
        static_cast<int64_t>(timestampMs)));
}

JNIEXPORT void JNICALL
Java_com_neurofocus_ai_nativebridge_NativeEngine_calibrate(JNIEnv* env,
                                                           jclass /*clazz*/,
                                                           jlong handle,
                                                           jfloatArray landmarks) {
    auto* engine = reinterpret_cast<SignalEngine*>(handle);
    if (engine == nullptr || landmarks == nullptr) {
        return;
    }
    const jsize lmLen = env->GetArrayLength(landmarks);
    jfloat* lmPtr = env->GetFloatArrayElements(landmarks, nullptr);
    engine->calibrate(lmPtr, static_cast<int>(lmLen));
    if (lmPtr != nullptr) {
        env->ReleaseFloatArrayElements(landmarks, lmPtr, JNI_ABORT);
    }
}

JNIEXPORT jfloatArray JNICALL
Java_com_neurofocus_ai_nativebridge_NativeEngine_getMetrics(JNIEnv* env,
                                                            jclass /*clazz*/,
                                                            jlong handle) {
    auto* engine = reinterpret_cast<SignalEngine*>(handle);
    if (engine == nullptr) {
        return toJFloatArray(env, std::vector<float>(SignalEngine::kMetricCount, 0.0f));
    }
    return toJFloatArray(env, engine->getMetrics());
}

} // extern "C"
