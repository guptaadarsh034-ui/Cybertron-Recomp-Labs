# Beta and Stable Release Plan

**Planning date:** 2027-01-01  
**Original beta target:** 2026-12-25 — not achieved  
**Revised beta target:** To be set after on-device runtime validation  
**Stable release target:** April 2027 (or later in 2027 if validation requires it)

The original beta target has passed without a validated beta release. A revised beta date will be set only after the RootFS, Box64, Wine, and basic Windows test-app path have passed on a real device. The stable target is also conditional. Neither date promises that Transformers: War for Cybertron will boot or be playable; those claims require real-device testing.

## Beta scope (target: 2026-12-25)

- [x] Separate PC-compatibility development branch; preserve Xbox research branch.
- [x] Android launcher shell builds successfully in CI (v0.7.0 artifact).
- [ ] Implement a first-launch third-party licence review screen.
- [ ] Show the exact applicable agreement and version for every component requiring user acceptance.
- [ ] Record each genuine acceptance locally, tied to component and licence version.
- [ ] Re-prompt if an applicable agreement changes.
- [ ] Provide decline/exit behaviour; do not start components requiring acceptance if declined.
- [ ] Add a component manifest with upstream source, pinned version, checksum, SPDX identifier, redistribution status, required notices, and acceptance requirement.
- [ ] Verify at least one supported runtime setup path or clearly label runtime setup as experimental/not yet available.
- [ ] Produce a beta APK with an accurate list of implemented and unimplemented features.

## Stabilisation period (January–March 2027)

- [ ] Verify a legally distributable Wine-based runtime and ARM64 x86 translation path.
- [ ] Verify 32-bit x86 guest support; ARM64 host support alone is not enough.
- [ ] Validate graphics translation and Vulkan driver compatibility on real devices.
- [ ] Run an original minimal Windows test application before attempting the game.
- [ ] Add local PC-game-folder selection/import only after runtime validation.
- [ ] Test the actual PC game: launch, rendering, audio, input, stability, and performance.
- [ ] Fix crashes, installation errors, licence-flow bugs, and device-specific issues.
- [ ] Publish required third-party notices and source/attribution material.

## Stable release gate (target: April 2027 or later)

A stable launcher release requires repeatable installation and startup, correct licence handling, robust error reporting, documented supported devices/runtime combinations, and no known critical data-loss or security issues. Game compatibility must be described at the exact level verified by testing. If those gates are not met by April, delay stable release rather than overstate readiness.

## Licence-screen rules

1. Show the exact agreement for each component that requires user acceptance, with a readable copy/link and version.
2. The user actively chooses Accept or Decline for each required agreement.
3. Store acceptance locally and tie it to the exact agreement/version. Changed terms require renewed acceptance.
4. Never auto-click, forge, or sign an agreement for the user.
5. Open-source notices and attribution are not necessarily click-through agreements; display and bundle them as their licences require.
6. Components with unknown or incompatible redistribution terms must not be bundled. Prefer official downloads where permitted.
7. NVIDIA PhysX is optional until the PC game's actual dependency is established and redistribution terms are verified.

## Performance

The 18–22 FPS target remains experimental. Record average and 1% low FPS where possible, frame pacing, CPU/GPU load, RAM use, temperature, and sustained performance. Do not advertise results without measurements on the stated device and settings.

## Release truthfulness

A successful Android APK build proves only that the launcher compiles. It does not prove Wine starts, that the game launches, or that gameplay is usable. Release notes must distinguish: launcher opens, runtime installs, Windows test app starts, game process starts, title screen appears, and gameplay is tested.
