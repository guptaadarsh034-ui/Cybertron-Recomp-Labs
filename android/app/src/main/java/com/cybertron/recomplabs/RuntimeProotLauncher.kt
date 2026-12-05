package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/** Device-side smoke tests for the Android PRoot -> Linux -> Box64 -> Wine chain. */
internal object RuntimeProotLauncher {
    data class Result(val exitCode: Int, val output: String)

    private data class CommandResult(val exitCode: Int, val output: String, val timedOut: Boolean)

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

        require(root.isDirectory && File(root, "usr/bin/uname").isFile) {
            "Linux rootfs is missing or incomplete. Install all bundled runtime components first."
        }
        require(proot.isFile && loader.isFile && loader32.isFile && linker64.isFile) {
            "Bundled Android PRoot or its loader files are missing. Reinstall this APK."
        }
        require(File(root, box64.removePrefix("/")).isFile) {
            "Box64 is missing from the Linux rootfs. Install Box64 first."
        }
        require(File(root, wine.removePrefix("/")).isFile) {
            "Wine is missing from the Linux rootfs. Install Wine WOW64 first."
        }

        val report = StringBuilder()
        fun runStage(title: String, guestCommand: List<String>): Boolean {
            report.append("\n== ").append(title).append(" ==\n")
            val result = runGuestCommand(
                context, runtime, root, proot, loader, loader32, linker64, guestCommand
            )
            report.append(result.output.ifBlank { "(no output)" }).append('\n')
            if (result.timedOut) {
                report.append("FAIL: command exceeded its timeout.\n")
                return false
            }
            if (result.exitCode != 0) {
                report.append("FAIL: exit code ").append(result.exitCode).append('\n')
                return false
            }
            report.append("PASS: exit code 0\n")
            return true
        }

        if (!runStage("1/3 — PRoot Linux guest", listOf("/usr/bin/uname", "-m"))) {
            return Result(1, report.toString().trim())
        }
        if (!runStage("2/3 — ARM64 Box64 executable", listOf(box64, "--version"))) {
            return Result(2, report.toString().trim())
        }
        if (!runStage("3/3 — Box64 → Wine WOW64", listOf(box64, wine, "--version"))) {
            return Result(3, report.toString().trim())
        }

        report.append("\nALL THREE SMOKE TESTS PASSED. This still does not prove 32-bit PE execution, GUI, DXVK, audio, input, or game compatibility.")
        return Result(0, report.toString().trim())
    }

    private fun runGuestCommand(
        context: Context,
        runtime: File,
        root: File,
        proot: File,
        loader: File,
        loader32: File,
        linker64: File,
        guestCommand: List<String>
    ): CommandResult {
        val command = arrayListOf(
            linker64.absolutePath,
            proot.absolutePath,
            "--kill-on-exit",
            "-0",
            "--link2symlink",
            "-L",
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
            "BOX64_RCFILE=/etc/config.box64rc",
            "BOX64_LD_LIBRARY_PATH=/lib/x86_64-linux-gnu:/usr/lib/x86_64-linux-gnu"
        )
        command.addAll(guestCommand)

        val builder = ProcessBuilder(command)
            .directory(runtime)
            .redirectErrorStream(true)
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
                        if (output.length < 128 * 1024) {
                            output.append(buffer, 0, minOf(count, 128 * 1024 - output.length))
                        }
                    }
                }
            }
        }.apply { isDaemon = true; start() }

        val finished = process.waitFor(45, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            runCatching { process.inputStream.close() }
        }
        reader.join(3000)
        val captured = synchronized(output) { output.toString().trim() }
        return CommandResult(if (finished) process.exitValue() else -1, captured, !finished)
    }
}
