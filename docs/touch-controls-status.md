# Touch controls prototype — v0.22.2

Adds landscape touch layouts for keyboard, mouse/trackpad, and gamepad (dual analog sticks, D-pad, ABXY, shoulders, triggers, Start and Back). Controls emit local diagnostic events visible in the app.

## Integration status

The controls do not inject input into Wine, Box64, PRoot, or a Windows process. There is no guest display surface or input transport in this build; the event monitor explicitly reports that the transport is not connected. Text entry is local to the test screen. Physical Bluetooth/USB controller mapping is not implemented.

## Next required step

Implement and device-test a guest display/input transport, then route normalized key, pointer, and gamepad events into it. Do not describe this prototype as Windows/game input until that end-to-end path is verified. Android /dev/uinput access is not assumed for an ordinary app.
