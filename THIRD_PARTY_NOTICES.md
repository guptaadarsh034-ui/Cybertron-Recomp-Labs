# Third-party runtime notices

Cybertron Recomp Labs uses a separately downloaded Linux/Wine/Box64 runtime package set from the open-source Winlator project as an optional compatibility-runtime source.

- Upstream project: https://github.com/brunodev85/winlator
- Android application source: https://github.com/brunodev85/winlator-app
- Source revision pinned by the runtime package catalogue: f8a211ce7fd776de9a2642b45d166016876eaa86
- Upstream application source license: GNU Lesser General Public License, version 2.1 (LGPL-2.1).
- The root filesystem and Box64 archives are downloaded separately at runtime and are not bundled into this APK.

Each downloaded archive is checked against its immutable Git blob object ID and exact byte size before installation. Runtime packages contain additional third-party software with their own licenses; users should review the license and source notices supplied by the upstream project and by the individual components. No proprietary GameHub Lite binaries are copied into this project.


## Android PRoot

- Project: PRoot for Android
- Upstream: https://github.com/ahmed-alnassif/proot
- Upstream source: https://github.com/termux/proot
- Pinned release: v26.10.08-a179d3e
- Package: proot-aarch64.zip
- Package SHA-256: d621d71fb68bf07accbada37ffc4208cf4a963eed70916ee68f848cbd9555cc3
- Licence: GNU Affero General Public License, version 3 (AGPL-3.0)
- Licence text: https://www.gnu.org/licenses/agpl-3.0.txt

The Android build workflow downloads this unmodified upstream ARM64 package, verifies its SHA-256, and packages the PRoot executable and loader binaries in the APK. Cybertron Recomp Labs does not claim authorship of PRoot. Any redistribution must preserve the applicable licence notices and satisfy AGPL-3.0 source-availability obligations.
