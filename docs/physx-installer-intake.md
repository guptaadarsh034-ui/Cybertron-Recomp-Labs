# PhysX installer intake — v0.16.0

## User-supplied installer inspection

The supplied `setup.exe` was inspected locally (it is not committed to this repository or uploaded to CI):

- Size: 993,200 bytes
- SHA-256: `fa90df694e964910fcf4b29e85e714086d2f60d5b3eb3ff2b5234f74d413f8d3`
- PE machine: `0x014C` (Intel x86)
- Optional-header magic: `0x010B` (PE32)
- Embedded strings include InstallShield runtime identifiers such as `InstallShieldMSIDelete10`, `ISSetup`, and `ISSetup.dll`.

The user identifies this as the NVIDIA PhysX setup launcher. The static inspection confirms it is a 32-bit x86 InstallShield Windows executable, but the small launcher alone does not establish which PhysX version or prove that all installer payload files are present. Keep any companion data files from the original installer package together when installation is attempted.

## v0.16 importer correction

The v0.14 importer rejected files when Android's Storage Access Framework returned a display name without a literal `.exe` suffix. v0.16 removes that fragile filename-suffix requirement for the PhysX picker and validates the actual PE header instead. It accepts only a 32-bit x86 Windows PE executable, then copies it to app-private storage with a 512 MiB limit and SHA-256 digest. A non-PE file or a different architecture is still rejected.

This is staging and inspection only. It does not execute the installer or install PhysX.

## Runtime dependencies still missing

The repository currently contains no working guest execution stack. The following components are not integrated:

1. ARM64 Linux root filesystem and extraction/upgrade manager.
2. x86-to-ARM64 guest translation layer selected for this exact 32-bit x86 Windows process.
3. Wine build, Wine server, and prefix creation.
4. Proven PE32 x86 guest process launcher and process lifecycle/logging.
5. PhysX installer invocation inside an isolated Wine prefix, with the actual installer terms shown to and accepted by the user.
6. PhysX installation verification (files, registry/runtime state, dependency load test).
7. Direct3D 9 translation layer and render test on Adreno 710.
8. Guest audio bridge and test.
9. Guest input bridge and test.
10. Game launch profile and local game-file selection.

These are genuine missing implementation components, not just missing filenames. Adding arbitrary archives or copying proprietary files from GameHub/another emulator would not make them functional and may violate licences. Each runtime component needs a pinned upstream build, verified checksum/signature, licence and redistribution review, ABI compatibility, and device test before it can be integrated.

## Required next proof gates

- Run harmless PE32 x86 and x86_64 Windows test programs on the OPPO F29 5G.
- Create and verify an isolated Wine prefix.
- Launch this exact user-provided PhysX setup package and capture its exit status/logs.
- Verify the installed PhysX runtime and its dependencies.
- Run a minimal Direct3D 9 test through the chosen Vulkan backend.
- Verify audio and input independently.
- Only then attempt the locally owned WFC game installation.

Do not auto-accept or sign any NVIDIA agreement. PhysX software CPU simulation and NVIDIA GPU-accelerated PhysX are distinct; an Adreno GPU does not become an NVIDIA GPU.
