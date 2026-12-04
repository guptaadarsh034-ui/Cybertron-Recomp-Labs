# Research Plan — PC Compatibility Route

## Objective

Determine whether the Windows PC edition of Transformers: War for Cybertron can run acceptably on Android ARM64 using a Wine-based compatibility environment.

## Current status

- Xbox 360 static recompilation is no longer the active route on this branch.
- The previous Xbox work remains on `integration/rexglue-android`.
- GameHub Lite APK was statically inspected as a reference; its proprietary code is not reused.
- The current Android APK is only a launcher/status shell, not a Windows runtime and not a game port.

## Work sequence

1. Identify the exact PC executable architecture, DirectX version, and required dependencies.
2. Validate a minimal 32-bit Windows application on the target Android device using a trusted existing compatibility environment.
3. Confirm a supported x86-to-ARM64 translation path, including 32-bit guest support.
4. Validate Direct3D translation and Vulkan driver compatibility independently.
5. Audit Wine, translator, DXVK, Mesa/Turnip, audio, and input licences.
6. Implement a local game-folder import and runtime manager.
7. Test the actual game with user-provided files stored locally.
8. Profile CPU/GPU frame time, memory, thermals, audio, input, and stability.
9. Release only a reproducible milestone with accurate claims.

## Non-goals

- No Xbox 360 PowerPC runtime on this branch.
- No distribution of game files or copyrighted assets.
- No copying of GameHub Lite's proprietary source or binaries.
- No automatic acceptance or signing of third-party licence agreements.
- No performance promises before measurements.
