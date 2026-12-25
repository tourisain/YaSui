package com.hzy.libp7zip;

public final class P7ZipApi {
    private P7ZipApi() {}

    public static native String get7zVersionInfo();

    public static native int executeCommand(String command);

    public static native int executeCommandArray(String[] args);

    static {
        System.loadLibrary("c++_shared");
        System.loadLibrary("p7zip");
    }
}
