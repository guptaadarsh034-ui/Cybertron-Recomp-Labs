# Runtime installation contract

This document defines the first app-private runtime inventory contract. It is not a claim that the runtime has been installed.

## Host policy

- Target ABI is currently arm64-v8a.
- Keep the Android system Vulkan implementation as the default.
- Never overwrite, patch, or replace Android system driver files.
- A Mesa/Turnip package may only be offered as an isolated, opt-in userspace backend after the exact Adreno device, Android version, Vulkan requirements, package licence and fallback behaviour have been verified.
- Do not assume a Vulkan driver can repair a broken kernel GPU driver or missing Android vendor services.

## Required runtime layers

1. Linux root filesystem and required command-line utilities.
2. An ARM64-compatible x86 translation path.
3. Wine and a generated per-game prefix.
4. A proven 32-bit x86 guest process path (not merely 32-bit Wine DLL directories).
5. DXVK for Direct3D 9, selected only after the guest process and Vulkan paths work.
6. Audio and input bridges.
7. Optional PhysX installation inside the Wine prefix, using the user's own installer and the installer's own interactive terms.

## Installation safety requirements

Every payload must have an immutable version, official source URL, published checksum or verified signature, licence identifier, required notices, source-code offer/obligations where applicable, ABI, archive format and a compatibility test record. Moving `latest` URLs and guessed hashes are prohibited.

Downloads must be written to a temporary file, size-limited, integrity-checked, then atomically promoted. Archive extraction must reject absolute paths, parent traversal, symlinks escaping the destination, duplicate conflicting entries and decompression bombs. Installation must be cancellable and recoverable; preserve the previous working runtime until the new one passes its self-test.

## Current implementation boundary

`RuntimeInventory.kt` reports expected app-private paths and distinguishes missing, present-but-unverified and blocked components. A file's presence never means the component is executable or compatible. No Wine, Box64, DXVK, Turnip, rootfs, audio bridge or input bridge is bundled by this commit.

## Mandatory gates

- PE32 x86 and x86_64 Windows test programs run on the target phone.
- Direct3D 9 test renders through DXVK on the selected Vulkan backend.
- Audio test tone is audible and cleanly shuts down.
- Input test reports touch/controller events correctly.
- The game remains locally imported; no game executable or assets are uploaded to CI.
