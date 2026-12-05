# Runtime gap audit — v0.16.0

Audit branch: `pc-compatibility`
Audit date: 2026-12-05

## What exists in this repository

- Android ARM64 launcher shell and local game-folder picker.
- PE executable-header inspection.
- Native Vulkan device/offscreen diagnostic.
- App-private runtime inventory UI.
- PhysX setup file intake with PE32 x86 validation, private copy, size limit and SHA-256.
- WFC setup launcher intake.
- Documentation of candidate runtime architecture and third-party licensing gates.

## What is absent

| Component | Repository status | Why it is required |
|---|---|---|
| Linux rootfs | Missing | Provides userspace tools and runtime environment |
| x86-to-ARM64 translator | Missing | Executes x86 guest code on ARM64 |
| Wine | Missing | Implements Windows APIs and prefixes |
| PE32 x86 process launcher | Blocked/unproven | The supplied PhysX setup is PE32 x86 |
| Prefix manager | Missing | Isolates Windows registry, files and dependencies |
| PhysX install runner/verifier | Missing | Executes installer and verifies result |
| DXVK/D3D9 | Missing | Translates game's Direct3D 9 calls |
| Guest audio | Missing | Routes Windows audio to Android |
| Guest input | Missing | Maps touch/controller input |
| Game process manager | Missing | Starts, monitors and logs the game process |

## Important distinction

A runtime inventory entry changing from MISSING to PRESENT_UNVERIFIED would only mean files were staged. It would not prove they run. The required end state is a versioned and licensed component plus a successful test on the target phone.

## Integration order

1. Select and pin an Android-compatible ARM64 guest stack.
2. Audit source/binary licence, notices, source obligations, ABI, version and integrity data for every component.
3. Implement safe app-private runtime installation, rollback and version manifests.
4. Prove PE32 and x86_64 guest execution on the OPPO F29 5G.
5. Integrate Wine prefix creation and process logging.
6. Run the user-provided PhysX setup interactively; do not auto-accept its terms.
7. Verify PhysX installation and game dependency loading.
8. Integrate and test D3D9/Vulkan, audio and input.
9. Attempt WFC only after the independent gates pass.

## Why runtime archives were not blindly added

The current repository audit identifies candidates, but does not contain approved, pinned, verified Android-compatible runtime packages for all these layers. Pulling random binaries from another emulator or copying GameHub's proprietary libraries is not a safe substitute. The runtime is also much larger than the current APK and should be installed as separately versioned, integrity-checked packages once their provenance and redistribution rights are confirmed.

## Game-data policy

The user's game files and the supplied installer remain local. They must not be committed to GitHub, embedded in the APK, or uploaded to CI.
