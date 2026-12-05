# Third-party runtime notices

Cybertron Recomp Labs uses a separately downloaded Linux/Wine/Box64 runtime package set from the open-source Winlator project as an optional compatibility-runtime source.

- Upstream project: https://github.com/brunodev85/winlator
- Android application source: https://github.com/brunodev85/winlator-app
- Source revision pinned by the runtime package catalogue: f8a211ce7fd776de9a2642b45d166016876eaa86
- Upstream application source license: GNU Lesser General Public License, version 2.1 (LGPL-2.1).
- The root filesystem and Box64 archives are downloaded separately at runtime and are not bundled into this APK.

Each downloaded archive is checked against its immutable Git blob object ID and exact byte size before installation. Runtime packages contain additional third-party software with their own licenses; users should review the license and source notices supplied by the upstream project and by the individual components. No proprietary GameHub Lite binaries are copied into this project.
