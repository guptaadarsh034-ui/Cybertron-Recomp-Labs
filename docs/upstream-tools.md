# Upstream PC Compatibility Components

This project will not copy proprietary GameHub Lite code or binaries. It will use public upstream projects only after checking their exact versions, licences, dependencies, and Android compatibility.

## Candidate components

- **Wine** — Windows API compatibility layer. It does not itself translate x86 instructions to ARM64.
- **Box64 / Box86 or another supported translator** — candidate x86 execution translation. The game is believed to be 32-bit x86; confirm that the selected setup supports the required 32-bit guest path on an ARM64 Android host.
- **DXVK** — translates supported Direct3D calls to Vulkan. Confirm the game's Direct3D version and the Android build's compatibility.
- **Mesa / Turnip** — possible Vulkan driver path for supported Qualcomm Adreno GPUs. Driver compatibility is device- and version-specific; never assume a newer driver is automatically faster.
- **SDL or another input/audio layer** — evaluate only after basic process launch and rendering work.

## Required audit for every component

Record:
1. Canonical upstream repository and exact release/commit.
2. SPDX licence identifier and full licence text.
3. Whether binary redistribution is permitted.
4. Required copyright notices and attribution.
5. Source-code offer or corresponding-source obligations.
6. Patent, trademark, and additional terms.
7. Whether a separate user agreement or explicit acceptance is required.
8. Build provenance, checksums, and security update process.

Unknown licence status means the component is not bundled.

## NVIDIA PhysX

Do not assume PhysX is needed. First establish whether this particular PC release imports or ships a PhysX runtime and identify the exact version. NVIDIA's terms and redistribution rights must be reviewed for that version. The project can automate notices and compliant packaging, but it cannot accept or sign a third-party agreement for the user.

## GameHub Lite

The supplied APK was inspected statically. It contains GameHub's own Wine-related UI and bridge libraries, but no identifiable standalone Wine/Box64/DXVK/Turnip runtime payloads. Its proprietary code is not copied. See [the APK audit](gamehub-lite-apk-audit.md).

## Integration rule

Prefer modular runtime downloads from legitimate upstream releases over embedding opaque binaries. Pin versions, verify hashes/signatures when provided upstream, preserve notices, and make the app stop when licence approval is required.
