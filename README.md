# Cybertron Recomp Labs

**Cybertron Recomp** is an independent research project exploring whether the Windows PC version of *Transformers: War for Cybertron* can run on Android ARM64 through a compatible Windows-on-Linux runtime.

> **Status: architecture research only. No game boot or playable Android build is available yet.**

## New development direction

The active branch, `pc-compatibility`, investigates a stack in the general family of:

```text
User-provided Windows PC game installation
              |
      Windows compatibility layer
       (Wine / compatible runtime)
              |
   x86 execution translation for ARM64
              |
 Direct3D translation / Vulkan graphics
              |
        Android ARM64
```

This is an architecture sketch, not a verified working configuration for this game. The exact 32-bit x86 execution path, Wine build, graphics translation layer, Vulkan driver, audio, input, and game-specific behavior must be tested independently.

## GameHub Lite APK inspection

The supplied GameHub Lite APK was inspected statically, not installed or executed. It contains a Wine-related Android interface and native bridge libraries including `libwinemu.so` and `libxserver.so`. The APK did not contain identifiable bundled Wine, Box64, DXVK, or Turnip runtime packages. GameHub's proprietary application code and libraries are not copied into this repository.

We will use GameHub as an architectural reference only. Runtime components must come from their own legitimate upstream sources, with licence and redistribution conditions reviewed before bundling.

## Prior Xbox 360 research

The Xbox 360 / PowerPC-to-Android implementation has been removed from this active branch to avoid mixing incompatible approaches. Its history remains available on the previous `integration/rexglue-android` branch. No history was rewritten.

## Legal and licensing policy

- Users must provide their own legally obtained PC game files. No game executable, assets, or proprietary game data belongs in this repository or CI.
- Do not copy GameHub Lite's proprietary code, resources, or libraries without permission.
- Preserve upstream licence notices and source-offer obligations for any redistributed open-source component.
- Do not auto-accept, forge, or sign third-party licence agreements on a user's behalf. The launcher may automate installation only where the licence permits it and must present required user-acceptance terms clearly.
- NVIDIA PhysX is not assumed to be required. We will first identify whether the PC game actually depends on PhysX and which version/API it uses.
- This project is independent and is not affiliated with Hasbro, Activision, NVIDIA, Microsoft, or the Transformers franchise owners.

## Performance goals

The initial target is a stable diagnostic launch on the user's Snapdragon 6 Gen 1 Android device. A later performance target of approximately 18–22 FPS is aspirational, not a promise. Optimisation will be measurement-led: Vulkan/driver selection, CPU translation overhead, shader cache, resolution scaling, frame pacing, thermal limits, and memory use.

## Development milestones

1. [x] Create a separate PC-compatibility branch and preserve the prior Xbox research branch.
2. [x] Remove the Xbox/PowerPC implementation from this branch.
3. [x] Inspect the supplied GameHub Lite APK at a static file level.
4. [ ] Confirm the PC game's exact architecture and graphics/API requirements from public metadata and user-side testing.
5. [ ] Select legal upstream Wine and ARM64 x86-translation components; document exact versions and licences.
6. [ ] Validate a minimal Windows test application on Android before attempting the game.
7. [ ] Add a game-file import flow that keeps all game data local.
8. [ ] Test launch, rendering, audio, input, stability, and performance on real devices.
9. [ ] Produce an APK only when the app contains a working, verified milestone.

## Repository

- `android/` — Android launcher shell and diagnostic UI.
- `docs/pc-compatibility-roadmap.md` — architecture and implementation sequence.
- `docs/gamehub-lite-apk-audit.md` — static inspection findings for the uploaded APK.
- `docs/` — research notes and licensing records.

**Explore. Experiment. Recompile.**
