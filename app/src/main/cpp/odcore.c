#include <jni.h>
JNIEXPORT jstring JNICALL
Java_ai_opendesign_android_MainActivity_nativeVersion(JNIEnv *env, jobject thiz) {
    return (*env)->NewStringUTF(env, "OpenDesign Android (arm64) - clean-room build");
}
