#include <jni.h>

// 32-bit phones: local models are not built for this ABI.
extern "C" JNIEXPORT jboolean JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeSupported(JNIEnv *, jclass) { return JNI_FALSE; }
