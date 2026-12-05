package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Installs a separately obtained runtime ZIP only after its SHA-256 is pinned
 * by a trusted component manifest. This does not download or supply binaries.
 */
internal object RuntimePackageInstaller {
    data class Result(val directory: File, val sha256: String, val bytesWritten: Long)

    fun installZip(
        context: Context,
        componentId: String,
        archive: File,
        expectedSha256: String,
        maxExpandedBytes: Long = 4L * 1024L * 1024L * 1024L
    ): Result {
        require(componentId.matches(Regex("[a-z0-9][a-z0-9_-]{0,47}"))) {
            "Invalid runtime component identifier."
        }
        require(expectedSha256.matches(Regex("[0-9a-fA-F]{64}"))) {
            "A pinned SHA-256 digest is required."
        }
        require(archive.isFile && archive.length() > 0L) { "Runtime archive is missing or empty." }

        val actualDigest = FileInputStream(archive).use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
        require(actualDigest.equals(expectedSha256, ignoreCase = true)) {
            "Runtime archive SHA-256 does not match the pinned manifest."
        }

        val runtimeRoot = File(context.filesDir, "runtime").canonicalFile
        if (!runtimeRoot.exists() && !runtimeRoot.mkdirs()) {
            throw IllegalStateException("Cannot create private runtime directory.")
        }
        val destination = File(runtimeRoot, componentId).canonicalFile
        require(destination.parentFile == runtimeRoot) { "Runtime destination escaped its root." }

        val staging = File(runtimeRoot, ".$componentId-staging")
        val backup = File(runtimeRoot, ".$componentId-backup")
        staging.deleteRecursively()
        backup.deleteRecursively()
        if (!staging.mkdirs()) throw IllegalStateException("Cannot create runtime staging directory.")

        var expanded = 0L
        try {
            ZipInputStream(FileInputStream(archive).buffered()).use { zip ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name.replace('\\\\', '/')
                    require(name.isNotBlank() && !name.startsWith("/") &&
                        !name.matches(Regex("^[A-Za-z]:.*")) &&
                        name.split('/').none { it == ".." || it == "." }) {
                        "Unsafe path in runtime archive."
                    }
                    val output = File(staging, name).canonicalFile
                    require(output.path.startsWith(staging.canonicalPath + File.separator) ||
                        output == staging) { "Archive entry escaped staging directory." }
                    if (entry.isDirectory) {
                        if (!output.exists() && !output.mkdirs()) {
                            throw IllegalStateException("Cannot create runtime directory.")
                        }
                    } else {
                        output.parentFile?.let {
                            if (!it.exists() && !it.mkdirs()) throw IllegalStateException("Cannot create runtime directory.")
                        }
                        FileOutputStream(output).buffered().use { sink ->
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                expanded += count
                                require(expanded <= maxExpandedBytes) { "Runtime archive exceeds expanded-size limit." }
                                sink.write(buffer, 0, count)
                            }
                        }
                    }
                    zip.closeEntry()
                }
            }
            require(staging.listFiles()?.isNotEmpty() == true) { "Runtime archive contains no files." }

            if (destination.exists() && !destination.renameTo(backup)) {
                throw IllegalStateException("Cannot preserve previous runtime package.")
            }
            if (!staging.renameTo(destination)) {
                if (backup.exists()) backup.renameTo(destination)
                throw IllegalStateException("Cannot activate staged runtime package.")
            }
            backup.deleteRecursively()
            return Result(destination, actualDigest, expanded)
        } catch (error: Exception) {
            staging.deleteRecursively()
            if (!destination.exists() && backup.exists()) backup.renameTo(destination)
            throw error
        }
    }
}
