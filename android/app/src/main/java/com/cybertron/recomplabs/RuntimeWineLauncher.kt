package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit

/** Minimal Box64 -> Wine command runner used for a headless Wine version smoke test. */
internal object RuntimeWineLauncher {
    data class Result(val exitCode: Int, val output: String)

    fun runVersionCheck(context: Context): Result {
        val root = File(context.filesDir, "runtime/rootfs").canonicalFile
        val box64 = File(root, "usr/local/bin/box64")
        val wine = File(root, "opt/wine/bin/wine")
        require(box64.isFile) { "Box64 executable is missing from the Linux rootfs." }
        require(wine.isFile) { "Wine executable is missing from the Linux rootfs." }

        val home = File(root, "home/xuser")
        val temp = File(root, "tmp")
        home.mkdirs()
        temp.mkdirs()

        val builder = ProcessBuilder(box64.absolutePath, wine.absolutePath, "--version")
            .directory(root)
            .redirectErrorStream(true)
        val env = builder.environment()
        env["HOME"] = home.absolutePath
        env["USER"] = "xuser"
        env["TMPDIR"] = temp.absolutePath
        env["PATH"] = File(root, "opt/wine/bin").path + ":" +
            File(root, "usr/local/bin").path + ":" + File(root, "usr/bin").path
        env["LD_LIBRARY_PATH"] = File(root, "usr/lib").path + ":" + File(root, "lib/aarch64-linux-gnu").path
        env["BOX64_LD_LIBRARY_PATH"] = File(root, "lib/x86_64-linux-gnu").path + ":" +
            File(root, "usr/lib/x86_64-linux-gnu").path
        env["BOX64_NOBANNER"] = "1"
        env["BOX64_DYNAREC"] = "1"
        env["BOX64_DYNACACHE"] = "0"

        val process = builder.start()
        val output = process.inputStream.bufferedReader().use { reader ->
            val result = StringBuilder()
            val buffer = CharArray(2048)
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                result.append(buffer, 0, count)
                require(result.length <= 256 * 1024) { "Wine self-check output exceeded its limit." }
            }
            result.toString()
        }
        if (!process.waitFor(90, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            throw IllegalStateException("Wine self-check timed out after 90 seconds.")
        }
        return Result(process.exitValue(), output.trim())
    }
}
