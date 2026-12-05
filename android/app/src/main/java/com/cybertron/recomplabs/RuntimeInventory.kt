package com.cybertron.recomplabs

import android.content.Context
import java.io.File

/**
 * Read-only inventory of optional Windows compatibility runtime payloads.
 *
 * This class deliberately does not mark a component usable merely because a
 * similarly named file exists. Each layer needs a versioned, licensed package
 * and a successful device-specific self-test before it can be enabled.
 */
internal object RuntimeInventory {
    enum class State { MISSING, PRESENT_UNVERIFIED, VERIFIED, BLOCKED }

    data class Component(
        val id: String,
        val title: String,
        val purpose: String,
        val expectedPaths: List<String>,
        val state: State,
        val detail: String
    )

    fun inspect(context: Context): List<Component> {
        val root = File(context.filesDir, "runtime")
        fun check(id: String, title: String, purpose: String, paths: List<String>,
                  blockedReason: String? = null): Component {
            if (blockedReason != null) {
                return Component(id, title, purpose, paths, State.BLOCKED, blockedReason)
            }
            val found = paths.filter { File(root, it).exists() }
            return if (found.isEmpty()) {
                Component(id, title, purpose, paths, State.MISSING,
                    "Not installed. No compatible, licence-cleared package is staged.")
            } else {
                Component(id, title, purpose, paths, State.PRESENT_UNVERIFIED,
                    "Files found: ${found.joinToString()}. Version, integrity, licence and runtime test are not yet verified.")
            }
        }

        val prootFiles = listOf("libproot.so", "libproot_loader.so", "libproot_loader32.so")
            .map { File(context.applicationInfo.nativeLibraryDir, it) }
        val prootComponent = if (prootFiles.all { it.isFile }) {
            Component("proot", "Android PRoot execution engine",
                "Runs ARM64 Linux userspace processes without root access.",
                prootFiles.map { it.absolutePath }, State.PRESENT_UNVERIFIED,
                "Bundled Android ARM64 PRoot and both loader files are present. Device-side ptrace and guest ELF execution still need a successful smoke test.")
        } else {
            Component("proot", "Android PRoot execution engine",
                "Runs ARM64 Linux userspace processes without root access.",
                prootFiles.map { it.absolutePath }, State.MISSING,
                "PRoot executable or loader files are missing from the installed APK.")
        }

        return listOf(
            prootComponent,
            check("rootfs", "Linux runtime filesystem",
                "Provides the userspace environment used by the Windows compatibility stack.",
                listOf("rootfs/usr", "rootfs/opt/wine")),
            check("cpu", "x86-to-ARM64 translation",
                "Runs x86 Windows/Wine processes on the ARM64 host.",
                listOf("rootfs/usr/local/bin/box64")),
            check("wine", "Wine",
                "Provides Windows API compatibility and the per-game prefix.",
                listOf("rootfs/opt/wine/bin/wine", "rootfs/opt/wine/bin/wineserver")),
            check("wow32", "32-bit x86 guest execution",
                "Required for a 32-bit x86 game executable and its installers.",
                listOf("rootfs/opt/wine/lib/wine/i386-windows", "rootfs/opt/wine/lib/wine/x86_64-windows"),
                "Blocked until a PE32 x86 test program is proven to execute on this ARM64 device."),
            check("d3d9", "Direct3D 9 translation",
                "Translates the game's Direct3D 9 calls to Vulkan.",
                listOf("graphics/dxvk/x64/d3d9.dll", "graphics/dxvk/x32/d3d9.dll"),
                "Blocked until the selected Wine + CPU-translation combination is running."),
            check("vulkan", "Vulkan graphics backend",
                "Uses the Android system Vulkan driver by default; optional alternatives require device validation.",
                listOf("graphics/driver/manifest.json")),
            check("audio", "Windows guest audio",
                "Routes guest audio to Android audio output.",
                listOf("audio/manifest.json")),
            check("input", "Windows guest input",
                "Maps Android touch/controller input to Windows input APIs.",
                listOf("input/manifest.json")),
            check("launcher", "Windows guest process launcher",
                "Starts guest Windows executables inside the configured runtime.",
                listOf("launcher/manifest.json")),
            check("physx", "PhysX runtime in Wine prefix",
                "Tracks the user-installed PhysX runtime after an installer has actually run in the game prefix.",
                listOf("prefixes/wfc/drive_c/windows/system32/PhysXCore.dll",
                    "prefixes/wfc/drive_c/windows/syswow64/PhysXCore.dll"))
        )
    }

    fun runtimeRoot(context: Context): File = File(context.filesDir, "runtime").apply {
        if (!exists()) mkdirs()
    }
}
