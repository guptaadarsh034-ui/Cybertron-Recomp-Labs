# Android Graphics Driver Detection and Fallback Policy

Status: v0.12.0 native Vulkan diagnostic groundwork. This is a design and diagnostic update, not a claim that a replacement driver is operational.

## Default: Android system driver

Android owns the GPU kernel driver and vendor userspace stack. Cybertron Recomp must not overwrite, patch, or replace system files. It should use the system Vulkan implementation first when a native probe confirms the required capabilities.

The app now calls a native NDK Vulkan probe to create a Vulkan instance, enumerate physical devices, report vendor/device IDs, device name, API/driver versions, and selected advertised device extensions. Android API level, supported ABIs, and Android-advertised Vulkan feature level/version are also reported. Enumeration does not prove rendering, swapchain presentation, DXVK, or game compatibility.

## Fallback policy

1. **System Vulkan:** preferred. A native Vulkan probe must enumerate the physical device, API version, extensions, formats, memory heaps, and limits before enabling a Vulkan renderer.
2. **Optional user-space driver:** investigate Mesa Turnip only for a verified Adreno/GPU/Android combination. Keep it isolated in app-private runtime storage, pin exact builds, verify integrity, and include required licences/notices. Never overwrite `/vendor`, `/system`, or Android driver libraries.
3. **Alternative renderer:** use an OpenGL-based path only if the selected Wine/graphics stack supports it and it passes a real test.
4. **Unsupported:** disable the incompatible backend and explain the failed capability. Do not silently load an unverified driver.

## Required validation

- [x] Detect GPU vendor/device identity and Vulkan physical-device properties natively.
- Check Vulkan version, required extensions, formats, and device limits.
- Match optional driver packages to GPU family, Android ABI, OS version, and runtime ABI.
- Run a Vulkan clear/present test, then a Direct3D 9 test through the selected translation layer.
- Keep a user-visible system-driver option and preserve rollback to the known-good backend.
- Log diagnostics locally; never collect or upload imported game files.

## OPPO F29 5G / Snapdragon 6 Gen 1

Turnip is a candidate, not a guaranteed fix. The exact GPU ID, firmware, Android Vulkan extensions, and driver behavior must be measured on the phone. A vendor driver may be newer or more compatible than a generic Mesa build.

## Implementation status

- [x] Android-advertised Vulkan feature and ABI diagnostic in app UI.
- [x] System driver designated as default policy.
- [x] Native Vulkan physical-device and selected extension probe.
- [ ] Verified Turnip build/device compatibility matrix.
- [ ] Isolated driver installer with integrity verification and rollback.
- [ ] Vulkan and Direct3D 9 render tests on target phone.

The native probe is diagnostic only. It does not repair broken system drivers, install Turnip, create a rendering surface, test swapchain presentation, or guarantee graphics compatibility. Those require separate implementations and on-device tests.
