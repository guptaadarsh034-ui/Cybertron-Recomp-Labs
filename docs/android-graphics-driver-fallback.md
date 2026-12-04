# Vulkan off-screen rendering diagnostic

Version 0.13.0 adds a native Vulkan off-screen clear/copy/readback test after physical-device enumeration.

The test creates a logical device using a graphics-capable queue, creates a 64x64 RGBA8 optimal image and a host-visible readback buffer, records image layout transitions, clears the image to a known colour, copies the image into the buffer, waits on a fence, and checks the first pixel against the expected UNORM values (64, 128, 191, 255).

A PASS means the selected system Vulkan implementation successfully completed this off-screen transfer/clear/readback path on that device. It does not test a window surface, swapchain presentation, shader compilation, rasterization, DXVK, Wine, or the game. A failure is reported with the Vulkan operation and VkResult where available.

No GPU driver files are replaced or installed. The system driver remains the only active backend in this milestone.
