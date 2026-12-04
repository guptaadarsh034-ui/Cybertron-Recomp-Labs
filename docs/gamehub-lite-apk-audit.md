# GameHub Lite APK — Static Audit

## Input

- File: `GameHub-Lite-v5.1.8-alt-antutu.apk`
- Size: 51,993,473 bytes (about 49.6 MiB)
- Inspection: ZIP contents and embedded DEX/native-library names only.
- The APK was not installed, launched, or modified.

## Findings

- The package contains Wine-related Android UI resources and classes, including `com.xj.winemu` and `com.winemu.core`.
- ARM64 native libraries include `libwinemu.so` and `libxserver.so`, along with media, file-system, GPU-info, and other JNI libraries.
- The inspected APK did not contain identifiable standalone Wine, Box64, Box86, DXVK, Turnip, or Mesa runtime package files.
- This is consistent with an app that downloads or installs compatibility environments separately, but the APK inspection alone does not prove exactly where or how those payloads are obtained.
- The APK includes proprietary GameHub application code. This project will not copy its DEX, resources, or native libraries.

## Engineering conclusion

Use GameHub Lite as a functional/UX reference only. Obtain Wine, CPU translation, graphics translation, and GPU driver components from their legitimate upstream projects. Pin versions and audit licences before redistribution.

## Limitations

This is not a complete reverse-engineering report. The binary manifest, network protocol, download endpoints, runtime archives, and behaviour were not analysed. No claims are made about the app's safety, authenticity, or performance.
