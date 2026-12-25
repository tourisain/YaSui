# Building libp7zip for Android

The checked-in `libp7zip.so` files were built from `cpp/` with an arm64 host
using Clang/LLD and the Android NDK 27 sysroot. The normal NDK toolchain is
x86_64-only and cannot execute on an aarch64 host, so the build uses the host
aarch64 Clang with `--target=aarch64-linux-android26`.

Key flags:

- `-std=gnu++14` (p7zip 16.02 does not compile cleanly as C++17)
- `-rtlib=compiler-rt -stdlib=libc++`
- `-Wl,-z,max-page-size=16384`
- link against the NDK sysroot and package `libc++_shared.so`

The resulting arm64 `libp7zip.so` has 16 KB ELF segment alignment. The armv7
build uses `--target=armv7a-linux-androideabi26`.

The only local modification to upstream p7zip is
`Java_com_hzy_libp7zip_P7ZipApi_executeCommandArray`, which passes an argv array
without shell/quote parsing and avoids the fixed 512-byte command parser.
