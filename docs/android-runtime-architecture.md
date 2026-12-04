# Android Runtime Architecture

The active design is now the PC compatibility route. The former Xbox 360 / PowerPC runtime was removed from this branch; its source history remains on `integration/rexglue-android`.

See [PC Compatibility Roadmap](pc-compatibility-roadmap.md) for the candidate Wine, x86 translation, Direct3D-to-Vulkan, and Android integration stack.

No Wine runtime, x86 translator, DXVK, Turnip driver, or game loader is integrated yet. The current Android app is only a research/status shell. A successful Android APK build proves the shell compiles, not that Windows software or the game runs.

The target device is an OPPO F29 5G with Snapdragon 6 Gen 1 and 8 GB RAM. Actual Vulkan capabilities, driver behaviour, available memory, sustained clocks, and thermal performance must be measured on-device.
