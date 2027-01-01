# PC Compatibility Roadmap

## Goal

Investigate running the Windows PC edition of Transformers: War for Cybertron on Android ARM64. This is not Xbox 360 emulation or PowerPC static recompilation.

## Candidate stack

- Windows API compatibility: Wine or a compatible Wine-based runtime.
- CPU translation: a supported x86-to-ARM64 execution layer. The game is believed to use 32-bit x86, so 32-bit guest support must be explicitly verified; ARM64 host support alone is insufficient.
- Graphics: Direct3D 9 translation to Vulkan, subject to a compatible DXVK build and device driver.
- Android GPU driver: use the device's supported Vulkan driver first. Qualcomm Turnip support depends on GPU generation, driver build, and runtime integration; never assume it is automatically faster or compatible.
- Audio/input: verify separately after a basic windowed render works.

This is a candidate design, not a tested recipe for this title.

## First validation sequence

1. Confirm the exact PC game build, executable architecture, DirectX version, and runtime dependencies from trustworthy public metadata.
2. On the target phone, test the game using an existing trusted compatibility app as a user-side feasibility check. Record app/runtime version, settings, launch result, graphics, audio, input, temperature, and frame rate.
3. Build a minimal original Windows test program and verify the proposed Wine + x86 translation path independently.
4. Verify Direct3D 9 to Vulkan translation on the target GPU.
5. Only then implement a standalone Cybertron Recomp launcher and local game-folder import.
6. Keep the compatibility runtime modular so versions and licences can be updated without rebuilding the entire app.

## GameHub Lite findings

See [gamehub-lite-apk-audit.md](gamehub-lite-apk-audit.md). Its APK contains a proprietary Android frontend and bridge libraries, but no identifiable bundled Wine/Box64/DXVK/Turnip runtime payloads. Do not extract or redistribute proprietary GameHub code. Use public upstream projects under their own licences.

## Licensing automation

Create a component manifest with component name, upstream URL, exact version/commit, SPDX licence identifier, redistribution permission, required notices, source-offer obligations, patent/attribution terms, and whether user acceptance is required.

Automation may:
- fetch only pinned, approved upstream releases;
- verify checksums and signatures where upstream provides them;
- collect and display licence/NOTICE files;
- generate a third-party notices screen and release bundle;
- stop CI when a component has unknown or incompatible terms.

Automation must not:
- click-through, forge, or claim a human accepted an agreement;
- sign agreements on behalf of the user;
- remove notices or bypass restrictions;
- bundle NVIDIA or PhysX binaries until the applicable redistribution terms are confirmed.

If a licence requires individual user acceptance, present the exact terms and record the user's own explicit choice locally.

## Performance work

Measure before tuning. Track CPU translation cost, GPU frame time, shader compilation stutter, RAM/VRAM pressure, storage I/O, audio latency, frame pacing, and thermal throttling. Candidate optimisations include:
- native ARM64 builds and release/LTO settings where upstream permits;
- asynchronous shader compilation and persistent shader cache where safe;
- sensible resolution scaling and frame pacing;
- avoiding unnecessary overlays and background services;
- selecting a compatible Vulkan driver/runtime combination based on repeatable benchmarks;
- keeping thermals and sustained clocks in view.

The 18–22 FPS goal is an experimental target, not a guarantee.

## Milestone status

- [x] Create a separate branch and preserve the Xbox research branch.
- [x] Remove Xbox/PowerPC implementation files from this branch.
- [x] Replace the old diagnostic screen with a PC-compatibility research shell.
- [x] Verify Android shell CI build (a prior APK compiled and passed packaging checks; the latest version still needs its own CI verification).
- [ ] Complete upstream runtime and licence audit.
- [ ] Prove a minimal Windows application works on the target phone.
- [ ] Test the actual PC game.

## Runtime foundation audit

The first Winlator source/runtime feasibility audit is documented in [Winlator Runtime Feasibility Audit](winlator-runtime-feasibility-audit.md). It records the inspected upstream source pin, actual runtime payload sizes, licensing gates, and the unresolved 32-bit x86 guest execution requirement. Do not start copying or packaging runtime binaries until the per-component licence and redistribution audit is complete.

## Source-level integration map

The follow-up source audit is documented in [Runtime Integration Map](runtime-integration-map.md). It traces the upstream root filesystem installer, Wine extraction and prefix generation, architecture-specific Wine DLL directories, graphics assets, and audio components. It also defines explicit PE32, Direct3D 9, and audio proof gates. These findings are architectural evidence only; none of those runtime components has yet been integrated into Cybertron Recomp.
