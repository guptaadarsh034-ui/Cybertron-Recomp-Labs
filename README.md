# Cybertron Recomp Labs

**Explore. Experiment. Recompile.**

Cybertron Recomp Labs is an independent Android ARM64 compatibility research project exploring whether the **Windows PC edition of Transformers: War for Cybertron** can be launched on Android devices through a Linux userspace, Windows compatibility software, and x86-to-ARM64 translation.

The project is experimental. It is **not an Xbox 360 emulator, not a completed native recompilation, and not currently a verified playable Android port**.

> [!IMPORTANT]
> **Current status: experimental runtime integration.** The repository contains an Android launcher, pinned upstream runtime assets, RootFS installation code, and startup plus uncaught-Java-exception logging. Packaging those components does not prove that they execute correctly on a phone. Wine startup, 32-bit Windows application execution, Direct3D rendering, and the game itself still require real-device verification.

## Project at a glance

| Item | Details |
|---|---|
| Project | Cybertron Recomp Labs |
| Target platform | Android ARM64 |
| Game edition under investigation | Transformers: War for Cybertron — Windows PC |
| Main development branch | `cybertron-wfc-remake` |
| Android test target | Snapdragon 6 Gen 1 class device |
| Development status | Experimental; not game-playable verified |
| Game files | Supplied and imported by the user; not distributed here |

## How the compatibility stack is intended to work

The project is investigating a layered approach:

```text
User's own Windows PC game files
              |
      Android launcher / importer
              |
       App-private Winlator RootFS
              |
      Android ProcessBuilder
              |
       ARM64 Box64 launcher
              |
       Wine + Wine WOW64
              |
   DXVK: Direct3D 9 -> Vulkan
              |
       Android ARM64 device
```

Each layer has to work before the next can be considered validated. In particular, the game's 32-bit x86 executable requires a working 32-bit Windows compatibility path; an ARM64 Android build alone is not sufficient.

## Runtime components

The current runtime packaging work includes pinned upstream packages for:

- **Linux root filesystem** — userspace files used by the runtime.
- **Box64** — x86-64 Linux application translation for ARM64.
- **Wine WOW64** — Windows API compatibility, intended to support 32-bit Windows applications.
- **DXVK** — Direct3D-to-Vulkan translation components.

The app includes code to verify and extract the bundled packages. The following are **not yet confirmed by packaging alone**:

- Android ProcessBuilder launching the bundled ARM64 Box64 binary with the app-private RootFS and its library paths on the target phone.
- Box64 and Wine startup, including the `wine --version` check.
- Execution of a 32-bit x86 Windows test application.
- DXVK deployment into a Wine prefix and a successful Direct3D 9/Vulkan test.
- Wine prefix creation and graphical Windows application display.
- Windows audio output and Android touch/controller input.
- Launching, rendering, or playing Transformers: War for Cybertron.

See [Android Runtime Execution Status](docs/android-runtime-execution-status.md) for the component inventory and outstanding proof tests.

## What the project is — and is not

**This project is:**
- An independent technical research and compatibility project.
- Focused on Android ARM64 and the Windows PC game edition.
- Built around independently sourced components with their own licences.
- Intended to keep user-provided game files on the user's device.

**This project is not:**
- An Xbox 360 / PowerPC emulator or the old Xbox recompilation branch.
- A guarantee that the game will boot or reach playable performance.
- A distributor of the original game, game assets, or proprietary GameHub files.
- Affiliated with Hasbro, Activision, NVIDIA, Microsoft, or the Transformers rights holders.

## Getting started

At this stage, the repository is primarily for development and testing. A successful APK build means the Android application compiled; it does **not** mean the Windows runtime or game works.

1. Open the repository's **Actions** tab and check the latest Android build for the `cybertron-wfc-remake` branch.
2. Download an APK only from a successful workflow artifact or a clearly identified project release.
3. Install it on a compatible ARM64 Android device. The Snapdragon 6 Gen 1 is a development test target, not a confirmed supported device.
4. Open the app and use its runtime installation controls, if available in that build.
5. Record whether RootFS installation completes and whether the app opens its Containers screen. The current branch does not yet include a verified end-to-end Windows test-app diagnostic.
6. Import only your own legally obtained Windows PC game files if and when the game-import and launch flow is available in that build.

Do not expect the game to launch until the Windows test-app, graphics, display, audio, and input validation steps have passed.

## Development roadmap

| Milestone | Status |
|---|---|
| Separate PC compatibility work from Xbox research | Complete |
| Android launcher shell and Java startup/crash logging | Implemented |
| Package pinned runtime archives and extraction support | Implemented in the runtime packaging work |
| Verify Box64 process launch and RootFS library loading on-device | Pending |
| Verify Box64 + Wine WOW64 startup | Pending |
| Run a 32-bit x86 Windows test application | Pending |
| Activate and test DXVK / Direct3D 9 | Pending |
| Add and verify Windows display, audio, and input | Pending |
| Import and launch the user's own game installation | Pending |
| Verify game rendering and actual gameplay | Pending |

The original beta target of **25 December 2026 was not met**. A revised beta date will be set only after the runtime passes its basic on-device validation gates. The stable-release target remains **April 2027 or later**, subject to testing. These are planning targets, not promises; a release will be delayed rather than advertised as stable without passing its test requirements.

- [PC Compatibility Roadmap](docs/pc-compatibility-roadmap.md)
- [Android Runtime Execution Status](docs/android-runtime-execution-status.md)
- [Beta and Stable Release Plan](docs/beta-release-plan.md)
- [GameHub Lite APK Audit](docs/gamehub-lite-apk-audit.md)

## Device and performance goals

The initial device used for development testing is an **Oppo F29 5G with Snapdragon 6 Gen 1 and 8 GB RAM**. This is a test target only; compatibility has not been confirmed.

An eventual performance goal of approximately **18–22 FPS** is experimental and unverified. Any performance claim must include the device, runtime versions, graphics settings, resolution, temperature, and measured results.

## Winlator source foundation

The official [Winlator](https://github.com/brunodev85/winlator) source is tracked as a Git submodule at `vendor/winlator`, pinned to upstream commit `21fb449e9792825dfbaa220c307c0da7f18d074d`. GitHub Actions checks out this submodule and its nested submodules recursively.

This is a source dependency reference and an integration starting point; it does **not** mean the Winlator application has already been merged into Cybertron Recomp Labs, that its launcher has been game-restricted, or that the existing APK uses Winlator's complete display/input/runtime stack. Those changes require a separate Android application integration and device testing. The intended product direction is a dedicated launcher/profile for the user's own Windows PC copy of Transformers: War for Cybertron, not a general-purpose Windows game launcher.

Winlator is marked LGPL-2.1 upstream. Its nested submodules and bundled third-party components have their own licences and notices. Preserve the upstream history, notices, and applicable source/relinking obligations when modifying or distributing derived builds.

## GameHub Lite research

A supplied GameHub Lite APK was inspected statically as an architectural reference. Its proprietary application code and libraries are not copied into this project. Compatibility components must be obtained from their own upstream projects, and their licences and redistribution conditions must be respected.

Read the [GameHub Lite APK Audit](docs/gamehub-lite-apk-audit.md).

## Legal, licensing, and user responsibility

- You must provide your own legally obtained copy of the Windows PC game and any required game data.
- This repository and its releases must not contain the original game's executable, assets, or proprietary game data.
- Third-party runtime components remain subject to their respective licences. Required notices and corresponding-source obligations must be provided where applicable.
- Do not bypass, forge, or automatically accept third-party licence agreements. Any required user acceptance must be explicit.
- NVIDIA PhysX is not assumed to be required; its relevance and version must be established before integration.
- Project names and trademarks are used only to identify the subject of this independent research project.

This README describes the project's research direction and current implementation status. It is not a compatibility guarantee or legal advice.

## Community and development updates

- **Discord:** [Join the Cybertron Recomp Labs community](https://discord.gg/9248eUbjg)
- **YouTube:** [Cybertron Recomp Labs Official](https://youtube.com/@cybertronrecomplabsofficial?si=oGvraAb0YDyw0dyw)

## Repository structure

- `vendor/winlator/` — pinned upstream Winlator source and nested application/runtime code.
- `.github/workflows/` — automated Android build and artifact validation.
- `docs/` — architecture notes, runtime status, audits, roadmap, and release planning.

---

**Cybertron Recomp Labs**  
*Explore. Experiment. Recompile.*
