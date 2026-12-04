# Beta and Stable Release Plan

**Planning date:** 2026-12-04  
**Beta target:** 2026-12-11  
**Stable launcher target:** 2026-12-25

These are targets, not guarantees. The dates apply to the Android launcher and compatibility-runtime setup milestones; they do not promise that Transformers: War for Cybertron will boot or be playable by either date.

## Beta scope (target: 2026-12-11)

- [x] Separate PC-compatibility development branch; preserve Xbox research branch.
- [x] Android launcher shell builds successfully in CI (v0.7.0 artifact).
- [ ] Add a first-launch third-party licence review screen.
- [ ] Do not display a blanket acceptance checkbox until the exact applicable agreements are identified and shown.
- [ ] Persist each genuine user acceptance locally, recording component, licence identifier/version, and acceptance timestamp.
- [ ] Re-prompt when the applicable licence text/version changes.
- [ ] Provide decline/exit behaviour; never start a component that requires acceptance when the user has declined.
- [ ] Add a component manifest with upstream source, pinned version, checksum, SPDX identifier, redistribution status, required notices, and acceptance requirement.
- [ ] Produce a beta APK with a clear statement of what is and is not implemented.

## Stable launcher scope (target: 2026-12-25)

- [ ] Verify a legally distributable Wine-based runtime and ARM64 x86 translation path.
- [ ] Verify 32-bit x86 guest support; ARM64 host support alone is not enough.
- [ ] Validate graphics translation and Vulkan driver compatibility on real devices.
- [ ] Add local PC-game-folder selection/import only after runtime validation.
- [ ] Verify startup, error handling, licence gating, and local data handling.
- [ ] Publish third-party notices and source/attribution material required by each component's licence.
- [ ] Run repeatable tests on the target Snapdragon 6 Gen 1 device.
- [ ] Publish only claims supported by actual tests.

## Licence-screen rules

1. The screen must show the exact agreement for each component that requires user acceptance, with a link or readable copy and its version.
2. The user must actively choose Accept or Decline for each required agreement.
3. Acceptance must be local to the device and tied to the exact agreement/version. A changed agreement requires renewed acceptance.
4. The launcher must not auto-click, forge, or sign an agreement for the user.
5. Open-source notices and attribution are not necessarily click-through agreements; display and bundle them as their licences require.
6. Components with unknown or incompatible redistribution terms must not be bundled. Prefer downloading them from their official source when legally permitted.
7. NVIDIA PhysX is optional until the PC game's actual dependency is established and redistribution terms are verified.

## Release gates

A successful Android APK build proves only that the launcher compiles. It does not prove that Wine starts, that the game launches, or that gameplay is usable. The beta and stable release notes must state the exact verified level: launcher opens, runtime installs, Windows test app starts, game process starts, title screen appears, or gameplay is tested.

## Performance

The 18–22 FPS target remains experimental. Record average and 1% low FPS where possible, frame pacing, CPU/GPU load, RAM use, temperature, and sustained performance. Do not advertise a performance result without measurements on the stated device and settings.
