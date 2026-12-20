#include <jni.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_xeventhub_app_MainActivity_nativeArchitecture(JNIEnv *env, jobject /* thiz */) {
#if defined(__aarch64__)
    return env->NewStringUTF("arm64-v8a");
#elif defined(__arm__)
    return env->NewStringUTF("armeabi-v7a");
#else
    return env->NewStringUTF("unknown");
#endif
}
