# Runtime Integration Map — v0.11.0 groundwork

Audit date: 2026-12-04

This document records concrete source-level findings from the Winlator Android application at pinned commit `a030f552f452158a2db64fdb32b490fa19c0b48d`. It is an integration map, not an implementation or a claim that Cybertron Recomp can launch Windows software.

Upstream source: https://github.com/brunodev85/winlator-app/tree/a030f552f452158a2db64fdb32b490fa19c0b48d

## Installation architecture observed

### 1. Root filesystem

Upstream `RootFSInstaller` extracts `rootfs.tzst` using Zstandard into the app-managed root filesystem, maintains a rootfs version marker, and preserves selected user data directories while updating system files.

Implication: a compatible runtime installer needs an app-private filesystem layout, safe extraction, version tracking, failure cleanup, and an upgrade strategy. Merely downloading an archive is not enough.

### 2. Wine installation and prefix generation

Upstream `WineInstaller` extracts a Wine archive into a pre-install directory, checks for a 64-bit Wine executable, discovers the Wine version by running it through the guest-program launcher, and generates a Wine prefix using a guest environment component. The generated prefix is compressed for reuse.

Implication: Cybertron Recomp needs a working guest process-launch layer before Wine prefix generation can succeed. We cannot just copy the Wine files into Android assets and call that integration.

### 3. 32-bit Windows compatibility — unresolved gate

The upstream rootfs installer contains both `x86_64-windows` and `i386-windows` Wine system directories and a container pattern with both `system32` and `syswow64` trees. This is evidence that the upstream packaging accounts for both Windows DLL architectures. It does **not**, by itself, prove that the pinned ARM64 CPU translation setup can execute this game's 32-bit x86 process.

Required proof: run a known, harmless PE32 x86 Windows test executable inside the actual Android guest environment and capture its exit status and logs. Until then, the game's 32-bit executable is a blocker.

### 4. Graphics

The inspected upstream asset tree includes DXVK archives and multiple graphics-driver packages, including Turnip. The existence of these assets is not proof of compatibility with the Snapdragon 6 Gen 1 GPU or this game's Direct3D 9 workload.

Required proof: a minimal Direct3D 9 test application renders correctly through the selected D3D-to-Vulkan layer on the target phone.

### 5. Audio

The inspected asset tree includes `pulseaudio.tzst`, and its Windows component catalogue includes DirectSound and XAudio component groups. These are useful clues for the audio architecture, but do not prove that Cybertron Recomp has working Windows audio output.

Required proof: play a known test tone from a Windows guest program and verify audible output, routing, latency, and clean shutdown on the target Android device.

## Integration sequence

1. Audit and pin each required upstream source and binary independently; record its exact version, licence, source offer/obligations, notices, and redistribution permissions.
2. Implement a minimal app-private runtime directory and safe archive installer with version markers, integrity verification, cancellation, and rollback.
3. Establish guest process launch on ARM64 using a documented, licensed CPU translation path.
4. Verify Wine startup with a minimal Windows x86_64 test program.
5. Verify PE32 x86 execution. Do not infer this from the presence of WoW64 DLL directories.
6. Verify Direct3D 9 rendering on the target Adreno device.
7. Verify audio and input independently.
8. Only then attempt the locally imported game.

## Current Cybertron Recomp status

The existing v0.10.0 Android app remains a local folder selector and PE header inspector. No Wine installer, root filesystem, CPU translator, DXVK renderer, Windows audio bridge, or guest process launcher has been integrated into Cybertron Recomp yet.

No Winlator binary assets or proprietary GameHub Lite assets are copied into this repository by this audit.
