#include "engine_core.h"
#include "oboe_player.h"

#include <jni.h>

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeStart(JNIEnv*, jobject, jint engineIndex) {
    return oboe_start(engineIndex) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT void JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeStop(JNIEnv*, jobject) {
    oboe_stop();
}

extern "C" JNIEXPORT void JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeSetEngine(JNIEnv*, jobject, jint engineIndex) {
    oboe_set_engine(engineIndex);
}

extern "C" JNIEXPORT void JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeSetTarget(
    JNIEnv*, jobject, jfloat rpm, jfloat load, jfloat volume, jboolean audible, jboolean cut, jfloat slewMs) {
    oboe_set_target(rpm, load, volume, audible == JNI_TRUE ? 1 : 0, cut == JNI_TRUE ? 1 : 0, slewMs);
}

extern "C" JNIEXPORT jfloat JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeLatencyMs(JNIEnv*, jobject) {
    return oboe_latency_ms();
}

extern "C" JNIEXPORT jint JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeEngineCount(JNIEnv*, jobject) {
    return fo_engine_count();
}

extern "C" JNIEXPORT jint JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeDefaultEngine(JNIEnv*, jobject) {
    return fo_default_engine();
}

extern "C" JNIEXPORT jstring JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeEngineName(JNIEnv* env, jobject, jint index) {
    return env->NewStringUTF(fo_engine_name(index));
}

extern "C" JNIEXPORT jint JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeSampleRate(JNIEnv*, jobject) {
    return fo_output_rate();
}

extern "C" JNIEXPORT void JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeGearIn(JNIEnv*, jobject) {
    oboe_gear_in();
}

extern "C" JNIEXPORT jfloat JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeEngineIdle(JNIEnv*, jobject, jint index) {
    return fo_engine_idle(index);
}

extern "C" JNIEXPORT jfloat JNICALL
Java_dev_is300h_obd_audio_NativeEngineSound_nativeEngineRedline(JNIEnv*, jobject, jint index) {
    return fo_engine_redline(index);
}
