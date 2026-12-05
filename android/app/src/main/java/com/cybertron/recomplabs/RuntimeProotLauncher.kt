package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/** Runs guest Linux commands through the Android-native PRoot executable. */
internal object RuntimeProotLauncher {
    data class Result(val exitCode: Int, val output: String)

    fun runWineVersionCheck(context: Context): Result {
        val runtime = File(context.filesDir, "runtime")
        val root = File(runtime, "rootfs").canonicalFile
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val proot = File(nativeDir, "libproot.so")
        val loader = File(nativeDir, "libproot_loader.so")
        val loader32 = File(nativeDir, "libproot_loader32.so")
        val linker64 = File("/system/bin/linker64")
        val box64 = "/usr/local/bin/box64"
        val wine = "/opt/wine/bin/wine"
        require(root.isDirectory && File(root, "usr").isDirectory) {
            "Install the ARM64 Linux root filesystem first."
        }
        require(proot.isFile && proot.canExecute()) {
            "Android ARM64 PRoot is not installed. Install the PRoot runtime package first."
        }
        require(File(root, box64.removePrefix("/")).isFile) {
            "Box64 is missing from the Linux rootfs. Install Box64 first."
        }
        require(File(root, wine.removePrefix("/")).isFile) {
            "Wine is missing from the Linux rootfs. Install Wine WOW64 first."
        }

        val command = listOf(
            proot.absolutePath,
            "--kill-on-exit",
            "-r", root.absolutePath,
            "-w", "/",
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-b", "/system",
            "-b", "/apex",
            "/usr/bin/env",
            "HOME=/root",
            "USER=root",
            "TMPDIR=/tmp",
            "PATH=/opt/wine/bin:/usr/local/bin:/usr/bin:/bin",
            "BOX64_NOBANNER=1",
            "BOX64_DYNAREC=1",
            "BOX64_DYNACACHE=0",
            box64, wine, "--version"
        )
        val builder = ProcessBuilder(command)
            .directory(runtime)
            .redirectErrorStream(true)
        builder.environment()["HOME"] = context.filesDir.absolutePath
        builder.environment()["TMPDIR"] = context.cacheDir.absolutePath
        val process = builder.start()
        val output = process.inputStream.bufferedReader().use { reader ->
            val result = StringBuilder()
            val buffer = CharArray(2048)
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                result.append(buffer, 0, count)
                require(result.length <= 256 * 1024) { "PRoot/Wine self-check output exceeded its limit." }
            }
            result.toString()
        }
        if (!process.waitFor(120, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            throw IllegalStateException("PRoot → Box64 → Wine self-check timed out.")
        }
        return Result(process.exitValue(), output.trim())
    }
}
