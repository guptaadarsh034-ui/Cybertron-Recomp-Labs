# Android runtime execution status

This document describes the current `cybertron-wfc-remake` branch. It separates source and APK packaging from behaviour verified on a real Android device.

## Pinned upstream source

The build uses the Winlator source tree and its nested submodules at these exact revisions:

- Winlator: `21fb449e9792825dfbaa220c307c0da7f18d074d`
- Winlator Android app: `d8a1a25084afa1530e76cf2739b8aa730624b7f3`
- Gladio: `95b09faae04ffa23c604c25f1754550cf8155177`
- Vortek: `4e0d790ef8afee4766b40e194bc82d2505d5ea0f`

The GitHub Actions workflow checks these revisions before applying the Cybertron changes.

## Runtime assets present in the pinned application source

The upstream application source includes these runtime assets:

- `assets/rootfs.tzst` — Linux root filesystem.
- `assets/rootfs_patches.tzst` — upstream RootFS patch archive.
- `assets/box64/box64-0.4.4.tzst` and `assets/box64/default.box64rc` — ARM64 Box64 payload and configuration.
- `assets/dxwrapper/dxvk-2.4.1.tzst` — DXVK archive.
- `assets/wincomponents/direct3d.tzst` and other Windows component archives.
- `assets/pulseaudio.tzst` — PulseAudio runtime archive.
- Additional upstream graphics-driver and input-control assets.

The build workflow checks for the principal RootFS, Box64, DXVK, Direct3D component, and PulseAudio payloads in the generated APK. Presence in the APK proves packaging only; it does not prove that an asset was installed or executed successfully.

## Actual process-launch architecture

The pinned Winlator source does **not** use a separate PRoot executable in this integration.

The source-level launch path is:

1. `RootFSInstaller` extracts the RootFS into app-private storage.
2. `GuestProgramLauncherComponent` builds the guest environment and launches the RootFS's ARM64 `/usr/local/bin/box64`.
3. `ProcessHelper` uses Android `ProcessBuilder` to start that executable with the RootFS library paths and environment variables.
4. Box64 translates x86-64 Linux programs, including the Wine runtime.
5. Wine provides Windows API compatibility. Wine WOW64 is intended to support 32-bit Windows applications.
6. DXVK can translate Direct3D calls to Vulkan when it is installed and activated in the Wine environment.

This branch does not add PRoot. Older planning notes that describe PRoot as a bundled or required component are not accurate for this pinned Winlator source integration.

## Cybertron changes in the current build workflow

- Android application ID: `com.cybertronrecomplabs.tfwfc`.
- App version target: `1.1.7`, Android `versionCode 38`.
- Minimum Android SDK: 29 (Android 10).
- RootFS installation uses one archive extraction pass rather than first scanning the archive and then extracting it a second time.
- The RootFS progress indicator is configured as indeterminate before the dialog is shown.
- RootFS installation errors are logged, and the progress dialog is closed in a `finally` block.
- A Java crash logger writes app-private diagnostic records.
- The FileProvider authority in the manifest and the Java caller are both changed to the Cybertron application ID.
- The inherited navigation hides Shortcuts and About and routes normal startup to Containers.

The last item is a WFC-first navigation adjustment, **not** a completed WFC-only game launcher. The current app still inherits Winlator's general container/runtime interface. A dedicated WFC game-folder importer and executable-launch flow remain unfinished.

## Not yet verified on a real device

- RootFS installation completes reliably on the target OPPO F29 5G.
- The ARM64 Box64 process starts successfully with the installed RootFS libraries.
- Wine starts and reports its version through Box64.
- A harmless 32-bit x86 Windows PE test application runs successfully.
- Wine prefix creation and the required 32-bit Windows execution path work.
- DXVK is deployed and activated in a Wine prefix and a Direct3D 9 test renders through Vulkan.
- A persistent guest display/window lifecycle works.
- Windows guest audio reaches Android output correctly.
- Touch, virtual mouse/keyboard, and gamepad input work in an actual Windows program.
- Transformers: War for Cybertron launches, renders, produces audio, accepts input, or reaches gameplay.
- Thermal monitoring and automatic game shutdown are implemented and verified.

A successful APK build proves that the Android package compiled and passed the workflow's packaging checks. It does not prove Wine, Windows applications, or the game work on a phone.

## Licensing and redistribution notes

The Winlator application source and each bundled runtime component have their own licences and notices. Preserve the upstream notices and satisfy the applicable source and redistribution obligations for the exact components included in a release. The current pinned source integration does not include a separate PRoot executable, so a PRoot-specific binary or AGPL source-offer claim must not be attached to this build unless that component is added in a future revision.

This is a technical inventory, not legal advice. Review the exact release contents and their notices before distributing an APK.
