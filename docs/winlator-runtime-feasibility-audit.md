# Winlator Runtime Feasibility Audit (v0.11.0 groundwork)

Audit date: 2026-12-04

## Purpose

Evaluate an open-source Android Windows-compatibility foundation for Cybertron Recomp Labs. This is an architecture and packaging audit, not a claim that the game has launched.

## Upstream inspected

- Project: https://github.com/brunodev85/winlator
- Upstream application source submodule: https://github.com/brunodev85/winlator-app
- Winlator release inspected: v11.2.0
- Winlator source tree pins the app submodule at commit a030f552f452158a2db64fdb32b490fa19c0b48d.
- The upstream project README describes running Windows x86_64 applications using Wine and Box86/Box64. Its credits identify Wine, Box86/Box64, Mesa (Turnip/Zink/VirGL), DXVK and VKD3D.

## Concrete findings

The inspected Winlator application tree contains real runtime payloads, not just a launcher:

| Payload | Observed compressed/source-tree size |
|---|---:|
| rootfs.tzst | 65,254,618 bytes |
| rootfs_patches.tzst | 4,174,031 bytes |
| container_pattern.tzst | 7,399,363 bytes |
| Box64 0.4.4 archive | 4,540,371 bytes |
| DXVK 2.4.1 archive | 4,322,727 bytes |
| Turnip 26.2.0 archive | 2,659,862 bytes |
| Additional ARM64 shared libraries | Multiple |

The official Winlator 11.2.0 APK release asset is 157,549,075 bytes. A complete bundled compatibility environment is therefore far larger than 15 MB. A 15 MB APK target can only be an app/bootstrap package that downloads approved runtime payloads after installation, not a complete offline emulator package.

The inspected application tree contains a Box64 asset but no separately named Box86 payload in the filtered runtime asset inventory. The upstream README mentions Box86/Box64 generally, but this audit does not establish that the current release can run this game's 32-bit x86 executable. A Wine WoW64 / 32-bit guest execution proof is a hard gate before claiming compatibility.

## Cybertron Recomp integration rules

1. Do not copy GameHub Lite proprietary code, libraries, assets, branding or private runtime payloads.
2. Use Winlator only as an open-source architectural/source reference. Before incorporating any source or binary, pin its exact commit/version and audit that component's own licence, notices, redistribution terms and source obligations.
3. Keep game files user-imported and local. Never upload the game executable, assets or user installation to CI or the public repository.
4. Do not automate acceptance of NVIDIA, PhysX or other third-party agreements. Show applicable terms and require the user's own acceptance where needed.
5. Prefer a small signed Android bootstrap APK plus separately verified, licence-compliant runtime downloads if bundling the full runtime is impractical. Verify hashes and signatures where upstream publishes them.
6. Never report game bootability based only on APK installation or a Wine version string.

## Required proof gates

- [ ] Build a minimal ARM64 Wine/Box64 environment and verify its provenance and licence set.
- [ ] Establish whether the target's 32-bit x86 Windows executable can run through the selected Wine WoW64 / guest path. If not, select and validate a compatible 32-bit x86 translation route.
- [ ] Run a tiny original Windows PE32 test application through the Android runtime.
- [ ] Run a minimal Direct3D 9 test through the selected D3D9-to-Vulkan path on the target Adreno GPU.
- [ ] Confirm audio and input independently.
- [ ] Only then attempt the user's locally imported Transformers: War for Cybertron installation.

## Device and performance

Target device: OPPO F29 5G, Snapdragon 6 Gen 1, 8 GB RAM. GPU driver compatibility, memory headroom, thermal behaviour and frame rate must be measured on-device. The 18–22 FPS objective remains experimental and is not guaranteed.

## Current status

The v0.10.0 APK is a local-folder/executable-inspection research app. It does not include Wine, a CPU translator, DXVK or a game launcher. This audit is the first documented runtime-integration groundwork; it does not itself add runtime execution.
