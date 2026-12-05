package com.cybertron.recomplabs

import android.system.Os
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/** Installs the ARM64 PRoot release ZIP into private storage without trusting ZIP paths. */
internal object RuntimeZipInstaller {
    data class Result(val directory: File, val bytesWritten: Long, val files: Int)

    fun install(
        archive: File,
        destination: File,
        requiredFile: String,
        maxExpandedBytes: Long = 64L * 1024L * 1024L
    ): Result {
        require(archive.isFile && archive.length() > 0L)
        require(requiredFile.isNotBlank() && !requiredFile.startsWith("/") &&
            requiredFile.split('/').none { it == ".." || it == "." })
        val parent = destination.canonicalFile.parentFile ?: error("Invalid destination.")
        require(parent.exists() || parent.mkdirs()) { "Cannot create runtime package directory." }
        val staging = File(parent, ".${destination.name}-staging")
        val backup = File(parent, ".${destination.name}-backup")
        staging.deleteRecursively()
        backup.deleteRecursively()
        require(staging.mkdirs()) { "Cannot create package staging directory." }
        var expanded = 0L
        var files = 0
        try {
            ZipInputStream(FileInputStream(archive).buffered()).use { zip ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name.replace('\\\\', '/')
                    val parts = name.split('/').filter { it.isNotEmpty() }
                    require(name.isNotBlank() && !name.startsWith("/") &&
                        !name.matches(Regex("^[A-Za-z]:.*")) &&
                        parts.none { it == ".." || it == "." }) { "Unsafe ZIP entry path." }
                    val output = File(staging, parts.joinToString("/")).canonicalFile
                    require(output.path.startsWith(staging.canonicalPath + File.separator)) {
                        "ZIP entry escaped package staging."
                    }
                    if (entry.isDirectory) {
                        require(output.exists() || output.mkdirs()) { "Cannot create package directory." }
                    } else {
                        require(output.parentFile?.exists() == true || output.parentFile?.mkdirs() == true) {
                            "Cannot create package entry parent."
                        }
                        FileOutputStream(output).buffered().use { sink ->
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                expanded += count
                                require(expanded <= maxExpandedBytes) { "PRoot package expanded beyond safety limit." }
                                sink.write(buffer, 0, count)
                            }
                        }
                        files++
                    }
                    zip.closeEntry()
                }
            }
            val executable = File(staging, requiredFile)
            require(executable.isFile && executable.length() > 0L) {
                "PRoot archive is missing required executable: " + requiredFile
            }
            Os.chmod(executable.path, 0x1ED) // 0755
            val dest = destination.canonicalFile
            if (dest.exists()) require(dest.renameTo(backup)) { "Cannot back up existing PRoot package." }
            if (!staging.renameTo(dest)) {
                if (backup.exists()) backup.renameTo(dest)
                throw IllegalStateException("Cannot activate PRoot package.")
            }
            backup.deleteRecursively()
            return Result(dest, expanded, files)
        } catch (error: Exception) {
            staging.deleteRecursively()
            if (!destination.exists() && backup.exists()) backup.renameTo(destination)
            throw error
        } finally {
            staging.deleteRecursively()
        }
    }
}
