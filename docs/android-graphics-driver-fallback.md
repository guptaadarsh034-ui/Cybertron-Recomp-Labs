# Vulkan off-screen rendering diagnostic

Version 0.13.0 adds a native Vulkan off-screen clear/copy/readback test after physical-device enumeration.

The test creates a logical device using a graphics-capable queue, creates a 64x64 RGBA8 optimal image and a host-visible readback buffer, records image layout transitions, clears the image to a known colour, copies the image into the buffer, waits on a fence, and checks the first pixel against the expected UNORM values (64, 128, 191, 255).

A PASS means the selected system Vulkan implementation successfully completed this off-screen transfer/clear/readback path on that device. It does not test a window surface, swapchain presentation, shader compilation, rasterization, DXVK, Wine, or the game. A failure is reported with the Vulkan operation and VkResult where available.

No GPU driver files are replaced or installed. The system driver remains the only active backend in this milestone.


## On-device validation record (2026-12-04)

User-reported test device: OPPO F29 5G, Snapdragon 6 Gen 1, Adreno 710, Android API 37, arm64-v8a. The app's captured diagnostic report shows:

- Vulkan loader API: 1.4.0
- Physical device API: 1.3.284
- Driver version reported by Vulkan: 2150760528
- Device extensions reported: 149
- Graphics queue family: 0
- 64x64 RGBA8 off-screen clear/copy: PASS
- First readback pixel: RGBA 64, 128, 191, 255 (matches expected values)

This is evidence that the system Vulkan implementation completed the tested off-screen image transfer and readback path on this device. It is not evidence of swapchain presentation, shader execution/rasterization, DXVK, Wine, x86 translation, or game boot. Keep the system driver as the default; this test provides no reason to replace it with a fallback driver.
