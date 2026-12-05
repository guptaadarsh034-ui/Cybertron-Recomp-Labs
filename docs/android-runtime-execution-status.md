# Android runtime execution status

This document describes the current implementation, not a promise of game compatibility.

## Implemented in the Android app

- Private app-storage root filesystem installation from a SHA-256-pinned tar.zst archive.
- Box64 ARM64 overlay download and extraction.
- Wine WOW64 11.23 download with pinned byte count and SHA-256 verification, followed by tar.xz extraction into `runtime/rootfs/opt/wine`.
- DXVK 3.2 download with pinned byte count and SHA-256 verification, followed by tar.gz extraction into `runtime/graphics/dxvk`.
- Android ARM64 PRoot release package download, archive SHA-256 verification, and ZIP extraction into `runtime/proot`.
- A PRoot → ARM64 rootfs → Box64 → Wine `--version` smoke-test command path.

The external packages are downloaded into private app storage. They are not embedded in the APK.

## Required device-side verification

A successful Gradle build does not prove that PRoot can ptrace guest processes on a specific Android vendor kernel. The PRoot smoke test must be run on the target phone after installing rootfs, Box64, Wine and PRoot. The app must report the exit code and captured output. No successful device-side Wine run is claimed until this test passes.

## Still not implemented or verified

- A persistent graphical display server and window lifecycle for Wine applications.
- Windows guest audio output bridge.
- Android touch/controller to Windows guest input bridge.
- A general Windows PE process launcher with process lifecycle, exit status, and log capture.
- DXVK DLL deployment/activation into a Wine prefix and Vulkan/D3D9 smoke test.
- Wine prefix creation and PhysX installer execution.
- PhysX DLL presence and runtime loading test.
- Transformers: War for Cybertron launch, rendering, audio, input, and gameplay.

## Architecture constraints

PRoot provides a rootless Linux userspace on the Android host kernel; it is not a separate Linux kernel or virtual machine. Box64 translates x86-64 Linux ELF programs. Wine supplies Windows API compatibility. DXVK translates Direct3D calls to Vulkan. Each layer must work before the next layer can be validated.

Wine setup programs with a graphical interface also require a working guest display server. PhysX installers must be run by the user and any licence terms must be accepted by the user; the app must not silently accept agreements.

## PRoot source and licence

The Android ARM64 PRoot binary is obtained from the Android NDK-built `ahmed-alnassif/proot` release. That upstream repository identifies its package as AGPL-3.0 licensed. The project must retain the upstream licence notices and provide corresponding source obligations for any redistributed binary.
