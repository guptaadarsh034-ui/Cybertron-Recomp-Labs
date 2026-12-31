package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Creates the dedicated WFC Wine prefix inside the app-private Linux rootfs.
 * This provisions a Wine prefix only; it does not install or execute the game.
 */
internal object WfcPrefixProvisioner {
    private const val PREFIX_GUEST = "/home/xuser/.wine-wfc-pc"

    data class Result(val prefix: File, val output: String)

    fun create(context: Context): Result {
        val runtime = File(context.filesDir, "runtime")
        val root = File(runtime, "rootfs").canonicalFile
        val proot = File(context.applicationInfo.nativeLibraryDir, "libproot.so")
        val loader = File(context.applicationInfo.nativeLibraryDir, "libproot_loader.so")
        val loader32 = File(context.applicationInfo.nativeLibraryDir, "libproot_loader32.so")
        val linker64 = File("/system/bin/linker64")
        val box64 = File(root, "usr/local/bin/box64")
        val wineboot = File(root, "opt/wine/bin/wineboot")
        require(root.isDirectory) { "Linux root filesystem is not installed." }
        require(proot.isFile && loader.isFile && loader32.isFile && linker64.isFile) {
            "Bundled PRoot or its Android loaders are missing."
        }
        require(box64.isFile && wineboot.isFile) {
            "Box64 or Wine WOW64 wineboot is missing. Runtime installation is incomplete."
        }

        val prefix = File(root, PREFIX_GUEST.removePrefix("/")).canonicalFile
        require(prefix.path.startsWith(root.path + File.separator)) {
            "WFC Wine prefix path escaped the private Linux rootfs."
        }
        if (File(prefix, "system.reg").isFile && File(prefix, "user.reg").isFile) {
            return Result(prefix, "Existing WFC Wine prefix found; it was preserved.")
        }
        require(prefix.exists() || prefix.mkdirs()) {
            "Cannot create private WFC Wine prefix directory. Check available storage."
        }

        val command = listOf(
            linker64.absolutePath, proot.absolutePath,
            "--kill-on-exit", "-0", "--link2symlink", "-L",
            "-r", root.absolutePath, "-w", "/",
            "-b", "/dev", "-b", "/proc", "-b", "/sys", "-b", "/system", "-b", "/apex",
            "/usr/bin/env",
            "HOME=/home/xuser", "USER=xuser", "TMPDIR=/tmp",
            "PATH=/opt/wine/bin:/usr/local/bin:/usr/bin:/bin",
            "WINEPREFIX=$PREFIX_GUEST", "WINEARCH=win64",
            "WINEDEBUG=-all", "BOX64_NOBANNER=1", "BOX64_DYNAREC=1",
            "BOX64_RCFILE=/etc/config.box64rc",
            box64.absolutePath.replace(root.absolutePath, "") ,
            wineboot.absolutePath.replace(root.absolutePath, ""),
            "--init"
        )
        val process = ProcessBuilder(command)
            .directory(runtime)
            .redirectErrorStream(true)
            .apply {
                environment()["PROOT_LOADER"] = loader.absolutePath
                environment()["PROOT_LOADER_32"] = loader32.absolutePath
                environment()["PROOT_TMP_DIR"] = context.cacheDir.absolutePath
                environment()["TMPDIR"] = context.cacheDir.absolutePath
            }
            .start()
        val output = StringBuilder()
        val reader = Thread {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    synchronized(output) {
                        if (output.length < 96 * 1024) output.append(line).append('\n')
                    }
                }
            }
        }.apply { isDaemon = true; start() }
        val finished = process.waitFor(180, TimeUnit.SECONDS)
        if (!finished) process.destroyForcibly()
        reader.join(3000)
        val captured = synchronized(output) { output.toString().trim() }
        require(finished) { "Wine prefix creation timed out after 180 seconds. $captured" }
        require(process.exitValue() == 0) {
            "Wine could not initialise the WFC prefix (exit ${process.exitValue()}). $captured"
        }
        require(File(prefix, "system.reg").isFile && File(prefix, "user.reg").isFile) {
            "wineboot exited successfully but the expected Wine registry files are missing."
        }
        return Result(prefix, captured.ifBlank { "WFC Wine prefix created successfully." })
    }
}
