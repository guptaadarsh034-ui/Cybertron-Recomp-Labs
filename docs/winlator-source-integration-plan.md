# Winlator source integration plan

## Upstream source

- Project: https://github.com/brunodev85/winlator
- Pinned upstream commit: 21fb449e9792825dfbaa220c307c0da7f18d074d
- Local submodule path: `vendor/winlator`
- Upstream application source is itself composed of nested Git submodules; CI checks them out recursively.
- Upstream repository identifies its licence as LGPL-2.1. Each nested submodule and bundled component must be audited separately.

## Scope

Use Winlator as the Android application and compatibility-runtime foundation, then adapt the product into a dedicated Transformers: War for Cybertron PC-game launcher/profile. Keep user-provided game files outside the repository and APK.

## Not yet implemented by adding this submodule

- No Winlator classes have yet been merged into the Cybertron Android app.
- No Winlator display server, renderer, audio bridge, or guest-input path has yet been wired into the current launcher.
- No WFC-only restriction or game-specific profile has yet been implemented.
- The current APK build continues to compile the existing Cybertron app; it does not compile the submodule as an integrated app.
- No device boot, game launch, or performance result is implied.

## Integration sequence

1. Audit upstream Gradle configuration, nested submodules, package/application IDs, native build scripts, and all third-party licences.
2. Establish a reproducible build of the unmodified upstream source in CI.
3. Port/adapt the Winlator application shell and required runtime components into the Cybertron product while preserving licence notices.
4. Add a single-game WFC profile, user-owned game import/validation, dedicated launch flow, and game-specific settings.
5. Connect and verify X11/graphics display, Wine/CPU translation, Direct3D 9 translation, audio, and touch/gamepad input.
6. Test on the Snapdragon 6 Gen 1 device; only advertise functionality proven on-device.

## Product boundary

The app should guide users to import their own legitimate Windows PC game installation. Do not bundle the game's executable, assets, or proprietary data. Do not claim that a game-specific launcher makes the underlying compatibility runtime exclusive or that the game works until verified.
