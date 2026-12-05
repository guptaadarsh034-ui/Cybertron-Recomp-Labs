# Runtime payload integration plan — v0.17 groundwork

This repository currently contains an Android Vulkan probe, PE inspection, installer intake, a read-only runtime inventory, and a verified ZIP package installer. It does **not** contain the runtime payloads listed below.

## Runtime layers and selected integration direction

| Layer | Candidate upstream | Integration status | Required proof |
|---|---|---|---|
| Linux userspace/rootfs | Winlator's documented Ubuntu rootfs packaging / independently built ARM64 userspace | Not bundled | Extract, run ARM64 shell tools, validate libc and filesystem layout |
| x86-64 translation | Box64 | Not built or bundled | Execute known Linux x86-64 test binary under ARM64 userspace |
| 32-bit Windows x86 | Wine x86-64 WoW64 + Box64 is the first candidate; Box32 is not assumed stable | Not integrated | Execute a harmless PE32 x86 Windows test program and capture exit code |
| Windows API/prefix | Wine | Not built or bundled | Create a prefix, run wineboot, run a known Windows test |
| PhysX | User-provided NVIDIA PhysX installer, inside the WFC Wine prefix | Import only; not executed | Installer exits successfully and expected runtime DLLs are found in the prefix |
| D3D9 | DXVK | Not bundled | D3D9 sample renders on the phone's Vulkan backend |
| Vulkan | Android system Vulkan driver first; optional isolated Turnip only after device validation | Native Vulkan probe exists; no guest driver bundle | Guest Vulkan/DXVK presentation test |
| Audio | Wine audio backend / PulseAudio-compatible bridge | Not integrated | Guest test tone audible with clean shutdown |
| Input | Android touch/gamepad bridge to guest input APIs | Not integrated | Verify touch and controller events in a Windows test program |
| Process launcher | Android-to-userspace guest process supervisor | Not integrated | Launch, capture stdout/stderr/exit code, terminate cleanly |

## Why no payload URLs or hashes are filled in yet

A component is not safe to install merely because an upstream project exists. Each selected artifact needs a fixed release, exact asset URL, SHA-256 from the publisher, architecture, archive layout, licence and notices, plus any source-code obligations. No moving latest URL or guessed checksum is accepted. The installer in RuntimePackageInstaller.kt refuses to install an archive unless the caller supplies a pinned 64-character SHA-256.

## Important architecture caveat

Box64 primarily translates x86-64 Linux programs. It is not, by itself, proof of 32-bit x86 Windows execution. Wine's WoW64 configuration and the selected translator must be built as a compatible set. Experimental Box32 support must not be presented as stable. The PE32 execution test is a hard gate before attempting the WFC installer or PhysX setup.

## Current implementation in this branch

- RuntimePackageInstaller.kt: SHA-256 checked ZIP import, bounded extraction, path traversal rejection, staging and rollback.
- RuntimeInventory.kt: inventory entries for rootfs, translator, Wine, PE32, DXVK, Vulkan, audio, input, guest process launcher and PhysX runtime.
- No third-party runtime binaries are currently bundled. The app cannot run Windows installers yet.

## Sources to audit and pin

- Winlator Android app/source: https://github.com/brunodev85/winlator-app
- Winlator runtime architecture: https://github.com/brunodev85/winlator
- Box64 source: https://github.com/ptitSeb/box64
- Wine source: https://gitlab.winehq.org/wine/wine
- DXVK source: https://github.com/doitsujin/dxvk

These are source leads, not permission to redistribute every asset found in a release. Each binary package requires its own licence review and immutable asset/hash record.
