#include <jni.h>
#include <string>

extern "C" JNIEXPORT jstring JNICALL
Java_com_vanfug_re2_MainActivity_startRE2Engine(JNIEnv* env, jobject /* this */, jstring gamePath) {
    const char* nativePath = env->GetStringUTFChars(gamePath, nullptr);
    std::string pathStr(nativePath);
    env->ReleaseStringUTFChars(gamePath, nativePath);

    std::string msg = "RE2 C++ Engine Initialized! Path: " + pathStr;
    return env->NewStringUTF(msg.c_str());
}
