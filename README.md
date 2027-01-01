# Cybertron Recomp Labs

**Explore. Experiment. Recompile.**

An independent Android ARM64 compatibility research project focused on investigating whether the **Windows PC edition of Transformers: War for Cybertron** can run on Android through a Linux userspace, Winlator/Wine compatibility software, and x86-to-ARM64 translation.

> **Status: experimental. Not a verified playable port.** A successful APK build proves only that the Android application compiled and packaged. It does not prove that Wine, a 32-bit Windows program, Direct3D 9, or the game itself runs on a phone.

## Current Android build

The release build workflow is **Build Cybertron WFC dedicated APK**. It runs from the `main` branch and builds the dedicated Winlator-based application source maintained on `cybertron-wfc-remake`, including its pinned upstream Winlator and nested submodules.

- Android package: `com.cybertronrecomplabs.tfwfc`
- Current build target: version **1.1.8**, versionCode **39**
- Architecture: ARM64
- Minimum Android version configured by the build: Android 10 (API 29)
- Target device for development: OPPO F29 5G, Snapdragon 6 Gen 1, 8 GB RAM
- Game files: supplied by the user; never included in this repository or APK.

The historical PowerPC/Xbox 360 research prototype remains separate and its workflow is manual-only. It is not the WFC Windows-PC release application.

## Intended compatibility stack

```text
User-provided Windows PC game files
             |
      Cybertron Android app
             |
       Winlator Linux RootFS
             |
       Box64 / ARM64
             |
       Wine / WOW64
             |
      DXVK / Vulkan
             |
        Android GPU
```

The APK packages the upstream Winlator foundation and project-specific startup, branding, and RootFS installation changes. The following still require real-device verification:

- RootFS installation and first startup on supported devices.
- Box64 process launch and library loading.
- Wine/WOW64 startup.
- Execution of a separate 32-bit x86 Windows test application.
- DXVK and Direct3D 9 rendering.
- Audio, touch, mouse, and controller input.
- Importing and launching the user's own WFC installation.
- Actual gameplay stability and performance.

Do not interpret the presence of runtime files in the APK as proof that those components are operational.

## Build and testing

Open **Actions → Build Cybertron WFC dedicated APK** on the `main` branch. Download the artifact only after the workflow completes successfully. A CI success is not a substitute for installation and runtime testing on a physical Android device.

For each new APK, the Android versionCode must increase. The workflow checks package identity, version metadata, required runtime assets, and the APK size before uploading the artifact.

## Device and performance goals

The OPPO F29 5G / Snapdragon 6 Gen 1 is a development test target, not a confirmed compatibility result. The eventual 18–22 FPS goal is experimental and unverified. Any performance report must include the device, runtime versions, resolution, graphics settings, temperature, and measured frame rate.

## Legal and licensing boundaries

- Use only a legally obtained Windows PC game copy that you are authorized to use.
- Do not upload game executables, copyrighted game assets, or proprietary game data.
- Winlator and bundled third-party components retain their own licences and notices. Preserve applicable source and relinking obligations when distributing modified builds.
- This independent research project is not affiliated with or endorsed by Hasbro, Activision, Microsoft, NVIDIA, or the Transformers rights holders.

## Community

- **Discord:** https://discord.gg/9248eUbjg
- **YouTube:** https://youtube.com/@cybertronrecomplabsofficial?si=oGvraAb0YDyw0dyw

---

**Cybertron Recomp Labs**  
*Explore. Experiment. Recompile.*
