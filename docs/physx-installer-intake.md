# PhysX installer intake — v0.14.0

The Android app can import a user-selected PhysX Windows installer through the Storage Access Framework. It accepts only a file whose name ends in .exe and whose PE headers identify a 32-bit x86 Windows executable. The selected file is copied to app-private storage at filesDir/third_party_installers/physx_setup.exe, with a 512 MiB safety limit and a SHA-256 digest recorded in app preferences. The original selected file is not modified.

This is staging and inspection only. The app does not execute the installer, emulate Windows, or install PhysX. A Wine runtime, a working ARM64-hosted 32-bit x86 guest process launcher, and an installer process-management layer are still absent. The UI must state this limitation clearly.

The exact installer version and its own bundled EULA must be inspected before installation is attempted. Do not assume that a generic NVIDIA PhysX driver EULA is the same agreement as the user's specific legacy PhysX installer. The user must personally review and accept any applicable installer terms. Importing the file is not acceptance of any licence.

The next engineering gates are: establish a licensed ARM64 guest execution path; prove PE32 x86 execution with a harmless test program; launch the staged PhysX installer in an isolated Wine prefix; capture exit status and logs; verify installed files and registry state; then test the game's dependency loading. PhysX software CPU execution, if supported by the game's selected version, is distinct from NVIDIA GPU-accelerated PhysX and does not turn an Adreno GPU into NVIDIA hardware.
