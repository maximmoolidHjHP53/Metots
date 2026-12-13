#include <jni.h>
#include <cstdint>
#include <algorithm>

extern "C" JNIEXPORT void JNICALL
Java_com_metots_core_sys_NativeMediaBridge_nativeEnhanceInPlace(JNIEnv* env, jclass, jintArray px) {
    if (!px) return;
    jsize n = env->GetArrayLength(px);
    jint* d = env->GetIntArrayElements(px, nullptr);
    for (jsize i = 0; i < n; ++i) {
        uint32_t p = static_cast<uint32_t>(d[i]);
        uint8_t r = std::min(255, int(((p >> 16) & 0xFF) * 1.05f));
        d[i] = (p & 0xFF00FFFFu) | (uint32_t(r) << 16);
    }
    env->ReleaseIntArrayElements(px, d, 0);
}
