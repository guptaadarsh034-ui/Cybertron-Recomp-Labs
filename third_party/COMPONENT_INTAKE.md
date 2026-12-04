# Third-party Runtime Component Intake

Status date: 2026-12-04 (v0.12.0 native Vulkan diagnostic)
Branch: `pc-compatibility`

This file is the intake gate for runtime code and binary payloads. It is deliberately not a download script: no component may be fetched, bundled, or installed until its exact version, source, integrity metadata, licence, notices, and redistribution terms are verified.

## Compatibility reference: GameHub Lite

Input previously inspected: `GameHub-Lite-v5.1.8-alt-antutu.apk` (51,993,473 bytes).

Static findings recorded in [the GameHub Lite audit](../docs/gamehub-lite-apk-audit.md):
- Android/JNI bridge libraries include `libwinemu.so` and `libxserver.so`.
- The APK did not contain identifiable standalone Wine, Box64, Box86, DXVK, Turnip, or Mesa runtime packages.
- The APK contains proprietary application code.

**Decision:** reference GameHub's user-facing workflow and compatibility concepts only. Do not copy its DEX, resources, native libraries, private payloads, download endpoints, or branding into this project. The two bridge-library names do not establish that they are independently reusable runtime layers.

## Candidate upstream components

| Layer | Candidate upstream | Intake status | Required proof before integration |
|---|---|---|---|
| Android runtime/container architecture | [Winlator](https://github.com/brunodev85/winlator) and [winlator-app](https://github.com/brunodev85/winlator-app) | Source architecture audited; no code vendored | Pin source commit and audit app plus every bundled dependency licence and notices |
| Windows compatibility | [Wine](https://www.winehq.org/) | Not selected/pinned | Exact Android-compatible build, architecture support, licence, patches, source obligations |
| ARM64 x86 translation | [Box64](https://github.com/ptitSeb/box64) | Candidate only | Confirm it supports the required guest process and selected Wine build |
| 32-bit x86 guest execution | To be determined | **Blocking unknown** | Demonstrate PE32 execution on ARM64; do not infer support from WoW64 DLL folders |
| Direct3D 9 translation | [DXVK](https://github.com/doitsujin/dxvk) | Candidate only | Exact version, Vulkan requirements, licence and D3D9 render test on target phone |
| Android system graphics driver | Android Vulkan/OpenGL system stack | Capability diagnostic added; native probe pending | Vulkan device/extension probe and real render test |\n| Adreno Vulkan fallback | [Mesa Turnip](https://gitlab.freedesktop.org/mesa/mesa) | Candidate only; not bundled | Exact GPU/device/Android match, isolated packaging, hashes, licence and render test |
| Audio | [PulseAudio](https://www.freedesktop.org/wiki/Software/PulseAudio/) or a verified Android-native bridge | Not selected | Guest-to-Android audio routing, latency, licence and audible test |
| Archive/decompression | Zstandard / verified upstream implementation | Not selected | Pin version, licence, archive path-safety tests and integrity verification |

These are candidate upstreams, not a declaration that every project is compatible with the target device or with one another. Version numbers in the Winlator feasibility audit describe inspected reference assets only; they are not approved Cybertron Recomp dependencies.

## Packaging policy

The complete runtime is too large and has too many independent licences to treat as ordinary Android app source files. Prefer:
1. a small Android bootstrap/application package;
2. separately versioned runtime payloads obtained only from approved upstream release locations;
3. SHA-256 (or stronger upstream-published signature) verification before extraction;
4. app-private installation directories, safe archive extraction, cancellation, rollback, and version markers;
5. an on-device diagnostic report that records component versions without collecting or uploading game files.

Do not add arbitrary third-party binaries to Git, Android assets, or CI. Do not download moving `latest` URLs in release builds.

## Mandatory compatibility gates

- [ ] Exact game executable architecture and graphics API confirmed from the user's local copy; the game itself stays local.
- [ ] A harmless Windows PE32 x86 test program executes successfully on the target ARM64 phone.
- [ ] A harmless Windows x86_64 test program executes successfully.
- [ ] Direct3D 9 test renders through the selected translation layer on the target Adreno GPU.
- [ ] Audio and input work independently.
- [ ] All third-party licences, notices, source offers, and redistribution permissions are recorded.
- [ ] Only then is the game launch path enabled.

## Current status

No GameHub Lite binary has been copied. v0.12.0 adds a native Vulkan loader and physical-device diagnostic and keeps the system driver as default. No replacement driver, Wine, CPU translator, DXVK, or audio runtime is integrated. No Wine, CPU translator, DXVK, Turnip, or audio runtime has yet been integrated. The current Android app remains the local game-folder picker and PE-header inspector. This intake file prevents unverified components from being mistaken for integrated functionality.
