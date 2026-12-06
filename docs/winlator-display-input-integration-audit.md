# Winlator X11 display and input integration audit

Date: 2026-12-06  
Target branch: `pc-compatibility`

## Purpose

This audit records the source-level work required before Cybertron can display a Wine desktop/game window and route touchscreen controls into it. It is not a claim that an X server, audio bridge, or game launch path is already integrated.

## Current Cybertron state

- `MainActivity` is a native Android launcher and runtime installer UI.
- `RuntimeWindowsProcessLauncher` starts a Windows PE process through Android PRoot, the ARM64 Linux rootfs, Box64, and Wine WOW64.
- The process launcher explicitly has no guest display server.
- `TouchControlsActivity` renders keyboard, mouse/trackpad, and gamepad controls, but its events are written to a local diagnostic log only.
- The manifest registers only the launcher and the touch-control prototype.
- The app currently has no X11 server activity, X11 socket server, guest X display endpoint, or input-event transport.
- The current Gradle dependencies do not include Winlator's AndroidX AppCompat, Preference, Material, or lifecycle dependencies.

## Upstream source audit

The public Winlator source tree was inspected as an implementation reference:

- `XServerDisplayActivity.java` coordinates the display, X environment, container, window manager, controls overlay, audio, and guest program lifecycle. It imports many Winlator-specific classes and is not a self-contained Activity that can be copied into this app.
- `XServerView.java` is a GLSurfaceView wrapper around `GLRenderer`; it requires a functioning XServer model and renderer implementation.
- `XServerComponent.java` starts an X11 Unix-socket server through `XConnectorEpoll`.
- `XConnectorEpoll.java` loads the native `winlator` library and calls JNI methods. The corresponding native build is mandatory.
- `GLRenderer.java` depends on a large renderer, window, cursor, shader/material, transformation, and GPU-helper source tree.
- `XEnvironment.java` manages lifecycle components; it is not equivalent to launching a single native executable.
- Winlator's CMake configuration includes separate native subprojects: `winlator`, `vortekrenderer`, `virglrenderer`, `midihandler`, `libadrenotools`, and `gladiorenderer`.

Reference repository: https://github.com/brunodev85/winlator-app  
Reference license file: https://github.com/brunodev85/winlator-app/blob/main/LICENSE (LGPL-2.1). Verify the license of each native subproject and bundled dependency independently before adapting or redistributing it.

## Why the current touch UI cannot control Wine yet

The prototype emits strings such as key-down, pointer movement, and gamepad-button events. It does not currently translate them into Android input events delivered to the X server, XTEST events, or Wine input devices. The transport must define:

1. Key identity and key-down/key-up mapping, including modifiers and text/IME input.
2. Relative and absolute pointer motion, mouse buttons, wheel, and pointer capture.
3. Gamepad axes, dead zones, button mapping, trigger ranges, and disconnect handling.
4. A lifecycle-safe connection to the guest display/input endpoint.
5. Event ordering and release-all behavior when the activity pauses or a control is cancelled.

## Required implementation sequence

1. **Source and licence inventory:** pin a specific Winlator commit; map every required Java/Kotlin class, native target, resource, asset, and transitive dependency; preserve LGPL notices and source/relinking obligations where applicable.
2. **Minimal X server bring-up:** integrate the X protocol server, Unix-socket connector and native JNI library; create an Activity that owns the server lifecycle and renders an XServerView. First test with a tiny Linux X11 client, not the game.
3. **Guest display plumbing:** configure the Linux guest's DISPLAY/socket path and verify a simple X11 test window appears on Android.
4. **Input bridge:** route the existing on-screen controls into the guest display/input stack; verify keyboard, pointer, and gamepad independently.
5. **Audio:** integrate and verify one audio path with an actual guest test tone.
6. **Graphics:** validate Vulkan/OpenGL path, then DXVK with a small Direct3D test application. A Vulkan device probe alone is not a DXVK test.
7. **Windows compatibility test:** launch a harmless 32-bit Windows GUI test program through the exact PRoot/Box64/Wine path.
8. **WFC validation:** only then attempt the user's imported game executable and report each failure with logs.

## Acceptance criteria

The display milestone is complete only when all of the following are demonstrated on a physical Android device:

- X server starts and stops without crashing or leaking processes.
- A Linux X11 test client creates a visible window.
- Keyboard press/release and text input reach the guest.
- Mouse motion, buttons, and wheel reach the guest.
- Virtual gamepad axes and buttons reach the guest.
- Activity pause/resume and orientation/lifecycle changes do not leave stuck input or orphaned processes.

The Windows milestone is separate: a Windows GUI test program must render through Wine before any WFC boot claim is made.

## Current result

**Audit complete; integration not yet complete.** No Winlator display source or proprietary GameHub code was copied into Cybertron as part of this audit. No APK/device/game functionality is claimed by this document.
