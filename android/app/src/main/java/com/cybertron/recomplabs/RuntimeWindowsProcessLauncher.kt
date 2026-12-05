package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Starts a Windows PE program through Android PRoot -> Linux ARM64 -> Box64 -> Wine WOW64.
 * The executable must already be present inside the guest rootfs. GUI programs still need
 * a guest display server; this class does not emulate one.
 */
internal object RuntimeWindowsProcessLauncher {
    data class Result(val exitCode: Int, val output: String, val timedOut: Boolean)

    fun launch(
        context: Context,
        guestExecutable: String,
        prefixName: String,
        arguments: List<String> = emptyList(),
        timeoutSeconds: Long = 300L
    ): Result {
        require(guestExecutable.startsWith("/") &&
            guestExecutable.split('/').none { it == ".." || it == "." }) {
            "Guest executable path must be an absolute path inside the Linux rootfs."
        }
        require(prefixName.matches(Regex("[A-Za-z0-9_-]{1,48}"))) {
            "Wine prefix name contains unsupported characters."
        }
        require(arguments.size <= 128 && arguments.all { it.length <= 4096 }) {
            "Windows process arguments exceed the supported limit."
        }
        require(timeoutSeconds in 1..3600) { "Process timeout must be between 1 and 3600 seconds." }

        val runtime = File(context.filesDir, "runtime")
        val root = File(runtime, "rootfs").canonicalFile
        val guestExeFile = File(root, guestExecutable.removePrefix("/"))
        require(root.isDirectory && guestExeFile.isFile) {
            "Windows executable is not staged inside the Linux rootfs: " + guestExecutable
        }

        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val proot = File(nativeDir, "libproot.so")
        val loader = File(nativeDir, "libproot_loader.so")
        val loader32 = File(nativeDir, "libproot_loader32.so")
        val linker64 = File("/system/bin/linker64")
        val box64 = "/usr/local/bin/box64"
        val wine = "/opt/wine/bin/wine"
        require(proot.isFile && loader.isFile && loader32.isFile && linker64.isFile) {
            "Bundled Android PRoot and its loader files are missing."
        }
        require(File(root, box64.removePrefix("/")).isFile &&
            File(root, wine.removePrefix("/")).isFile) {
            "Install Box64 and Wine WOW64 before launching a Windows program."
        }

        val guestPrefix = "/root/.wineprefixes/" + prefixName
        val command = ArrayList<String>()
        command.addAll(listOf(
            linker64.absolutePath, proot.absolutePath,
            "--kill-on-exit", "-0", "--link2symlink", "-L",
            "-r", root.absolutePath, "-w", "/",
            "-b", "/dev", "-b", "/proc", "-b", "/sys", "-b", "/system", "-b", "/apex",
            "/usr/bin/env",
            "HOME=/root", "USER=root", "TMPDIR=/tmp",
            "PATH=/opt/wine/bin:/usr/local/bin:/usr/bin:/bin",
            "WINEPREFIX=" + guestPrefix,
            "WINEARCH=win64",
            "BOX64_NOBANNER=1", "BOX64_DYNAREC=1", "BOX64_DYNACACHE=0",
            box64, wine, guestExecutable
        ))
        command.addAll(arguments)

        val builder = ProcessBuilder(command).directory(runtime).redirectErrorStream(true)
        builder.environment()["HOME"] = context.filesDir.absolutePath
        builder.environment()["TMPDIR"] = context.cacheDir.absolutePath
        builder.environment()["PROOT_LOADER"] = loader.absolutePath
        builder.environment()["PROOT_LOADER_32"] = loader32.absolutePath
        builder.environment()["PROOT_TMP_DIR"] = context.cacheDir.absolutePath
        val process = builder.start()
        val output = StringBuilder()
        val reader = Thread {
            process.inputStream.bufferedReader().use { input ->
                val buffer = CharArray(2048)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    synchronized(output) {
                        if (output.length < 512 * 1024) {
                            output.append(buffer, 0, minOf(count, 512 * 1024 - output.length))
                        }
                    }
                }
            }
        }
        reader.start()
        val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        if (!finished) process.destroyForcibly()
        reader.join(5000)
        val captured = synchronized(output) { output.toString().trim() }
        return Result(if (finished) process.exitValue() else -1, captured, !finished)
    }
}
