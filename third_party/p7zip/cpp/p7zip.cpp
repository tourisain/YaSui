#include <ndkhelper.h>
#include <cmd/command.h>
#include <vector>
#include <string>

JNIEXPORT jstring JNICALL
JNI_FUNC(get7zVersionInfo)(JNIEnv *env, jclass type) {
    return env->NewStringUTF(MY_VERSION_COPYRIGHT_DATE);
}

JNIEXPORT jint JNICALL
JNI_FUNC(executeCommand)(JNIEnv *env, jclass type, jstring command_) {
    const char *command = env->GetStringUTFChars(command_, nullptr);
    LOGI("CMD:[%s]", command);
    int ret = executeCommand(command);
    env->ReleaseStringUTFChars(command_, command);
    return ret;
}






extern "C" JNIEXPORT jint JNICALL
JNI_FUNC(executeCommandArray)(JNIEnv *env, jclass type, jobjectArray args_) {
    if (!args_) return 7;
    jsize argc = env->GetArrayLength(args_);
    if (argc <= 0 || argc > 256) return 7;
    std::vector<std::string> storage;
    std::vector<char *> argv;
    storage.reserve((size_t) argc);
    argv.reserve((size_t) argc);
    for (jsize i = 0; i < argc; ++i) {
        jstring js = (jstring) env->GetObjectArrayElement(args_, i);
        const char *utf = js ? env->GetStringUTFChars(js, nullptr) : nullptr;
        if (!utf) {
            if (js) env->DeleteLocalRef(js);
            return 7;
        }
        storage.emplace_back(utf);
        env->ReleaseStringUTFChars(js, utf);
        env->DeleteLocalRef(js);
    }
    for (auto &s : storage) argv.push_back(const_cast<char *>(s.c_str()));
    return main((int) argv.size(), argv.data());
}
