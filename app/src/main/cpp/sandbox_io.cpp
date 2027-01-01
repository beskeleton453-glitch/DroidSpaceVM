#include <jni.h>
#include <unistd.h>
#include <sys/stat.h>
#include <android/log.h>
#include <string>

#define LOG_TAG "DroidSpaceNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

namespace {
std::string g_virtual_root;
long g_page_size = 0;

long get_runtime_page_size() {
    if (g_page_size <= 0) {
        // Never hardcode 4096 on Android 15-17 devices
        g_page_size = sysconf(_SC_PAGESIZE);
    }
    return g_page_size;
}
} // namespace

extern "C" JNIEXPORT jint JNICALL
Java_com_droidspace_core_nativebridge_NativeSandbox_nativeGetPageSize(
        JNIEnv* /* env */,
        jclass /* clazz */) {
    return static_cast<jint>(get_runtime_page_size());
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_droidspace_core_nativebridge_NativeSandbox_nativeInitIoSandbox(
        JNIEnv* env,
        jclass /* clazz */,
        jstring virtual_root_jstr) {
    const char* root = env->GetStringUTFChars(virtual_root_jstr, nullptr);
    if (!root) return JNI_FALSE;

    g_virtual_root = root;
    env->ReleaseStringUTFChars(virtual_root_jstr, root);

    LOGI("Initialized IO sandbox root=%s pageSize=%ld",
         g_virtual_root.c_str(),
         get_runtime_page_size());
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_droidspace_core_nativebridge_NativeSandbox_nativeSetReadOnly(
        JNIEnv* env,
        jclass /* clazz */,
        jstring path_jstr) {
    const char* path = env->GetStringUTFChars(path_jstr, nullptr);
    if (!path) return JNI_FALSE;

    // Android 14-17 Safer Native DCL: loaded .so / .apk must be read-only
    int rc = chmod(path, S_IRUSR | S_IRGRP | S_IROTH);
    env->ReleaseStringUTFChars(path_jstr, path);
    return rc == 0 ? JNI_TRUE : JNI_FALSE;
}
