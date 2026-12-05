# Android runtime execution status\n\n## v0.22.0 diagnostic improvement\n\nThe launcher now exposes a three-stage, device-side smoke test: (1) execute `uname -m` inside the PRoot Linux guest, (2) execute the ARM64 Box64 binary and read its version, and (3) run Wine `--version` through Box64. Each stage has a 45-second timeout, bounded output capture, and a distinct failure stage. A successful result proves only these three command-line checks; it does not prove 32-bit Windows PE execution, GUI display, DXVK, audio, input, or game compatibility. This code still requires a real-device run before any stage can be marked verified.\n

This document distinguishes packaged components, installed components, and device-verified execution. A successful Gradle build does not prove that Windows programs run on a phone.

## Bundled in the v0.21.0 APK build

The Android build workflow downloads these immutable, pinned archives and embeds them under `assets/runtime/` before Gradle packaging:

- ARM64 Linux root filesystem from the pinned Winlator source commit (65,254,618 bytes; Git blob SHA-1 checked).
- Box64 0.4.4 ARM64 overlay from the same pinned source commit (4,540,371 bytes; Git blob SHA-1 checked), plus its default `/etc/config.box64rc` configuration (2,893 bytes; Git blob SHA-1 checked).
- Winlator rootfs patches overlay (4,174,031 bytes; Git blob SHA-1 checked), applied to the installed Linux rootfs.
- Wine WOW64 11.23 package (98,499,932 bytes; SHA-256 checked).
- DXVK 3.2 package (18,662,088 bytes; SHA-256 checked).
- Android ARM64 PRoot executable and its loader files are packaged in `lib/arm64-v8a/`.

The four primary runtime archives total 186,957,009 bytes before the rootfs-patches overlay (4,174,031 bytes), Box64 configuration (2,893 bytes), APK/DEX and native-library overhead. The build workflow verifies that all four assets are present and that the final APK is below 300 MiB. The app copies each embedded archive to cache, verifies its pinned size and digest, and passes it to the existing safe extractors. The archive cache copy is deleted after extraction.

## What is not proven by packaging

- PRoot must still pass a device-side ptrace and guest ELF smoke test on the target Android kernel.
- Box64 → Wine WOW64 must pass the on-device `wine --version` self-check.
- A 32-bit x86 PE test program must run successfully before the WOW64 layer is marked usable.
- DXVK DLLs are extracted but are not yet deployed/activated in a Wine prefix, and a Direct3D 9/Vulkan smoke test has not passed.
- Wine prefix creation and PhysX installer execution are not yet implemented/verified.
- A persistent guest display server and window lifecycle for Wine applications are not yet integrated.
- Windows guest audio output and Android touch/controller input bridges are not yet integrated.
- A complete Windows PE launcher with process lifecycle, exit status and log capture is not yet verified.
- Transformers: War for Cybertron launch, rendering, audio, input and gameplay are not verified.

## Architecture constraints

PRoot provides a rootless Linux userspace on the Android host kernel; it is not a separate Linux kernel or virtual machine. Box64 translates x86-64 Linux ELF programs. Wine supplies Windows API compatibility. Wine WOW64 is intended to support 32-bit Windows PE applications without a separate 32-bit Linux userspace. DXVK translates Direct3D calls to Vulkan. Each layer must work before the next can be validated.

Wine setup programs with a graphical interface also require a working guest display server. PhysX installers must be run by the user and any licence terms must be accepted by the user; the app must not silently accept agreements.

## Third-party licensing and source notices

- The Winlator application source is distributed under LGPL-2.1; the embedded rootfs and Box64 archives are copied unchanged from the pinned upstream commit. Individual packages inside the rootfs retain their own notices and licences.
- Wine is LGPL-2.1-or-later. The Wine build repository's scripts and build metadata are MIT-licensed; that MIT licence does not replace Wine's licence. Preserve the licence and source/notices included in the archive.
- DXVK is distributed under the zlib/libpng licence; preserve its notice.
- PRoot is distributed under AGPL-3.0. The exact Android ARM64 release used by the build is `ahmed-alnassif/proot` tag `v26.10.08-a179d3e`. The project must make the corresponding source and licence available with redistributed APKs.
- Box64 has its own upstream licence and notices; preserve the upstream notices accompanying the project.

This is a technical inventory, not a legal opinion. Before publishing APKs broadly, verify that all notices and corresponding-source obligations for the exact binary packages are satisfied.
