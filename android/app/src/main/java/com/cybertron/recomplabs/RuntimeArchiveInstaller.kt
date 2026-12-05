package com.cybertron.recomplabs

import android.system.Os
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import com.github.luben.zstd.ZstdInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream
import java.io.BufferedInputStream
import java.io.GZIPInputStream
import java.nio.file.Files
import java.nio.file.Paths

/** Extracts pinned tar archives into private runtime storage with path and symlink checks. */
internal object RuntimeArchiveInstaller {
    enum class Compression { XZ, GZIP, ZSTD }

    data class Result(val directory: File, val bytesWritten: Long)

    fun install(
        archive: File,
        destination: File,
        compression: Compression,
        requiredRelativePath: String,
        stripTopDirectory: Boolean = false,
        maxExpandedBytes: Long = 3L * 1024L * 1024L * 1024L
    ): Result {
        require(archive.isFile && archive.length() > 0L)
        require(requiredRelativePath.isNotBlank() && !requiredRelativePath.startsWith("/") &&
            requiredRelativePath.split('/').none { it == ".." || it == "." })
        val dest = destination.canonicalFile
        val parent = dest.parentFile ?: error("Invalid runtime destination.")
        require(parent.exists() || parent.mkdirs()) { "Cannot create runtime destination parent." }
        val staging = File(parent, ".${dest.name}-staging")
        val backup = File(parent, ".${dest.name}-backup")
        staging.deleteRecursively()
        backup.deleteRecursively()
        require(staging.mkdirs()) { "Cannot create runtime staging directory." }
        var expanded = 0L
        try {
            val source = BufferedInputStream(FileInputStream(archive))
            val decoded = when (compression) {
                Compression.XZ -> XZCompressorInputStream(source, true)
                Compression.GZIP -> GZIPInputStream(source)
                Compression.ZSTD -> ZstdInputStream(source)
            }
            TarArchiveInputStream(decoded).use { tar ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val entry = tar.nextTarEntry ?: break
                    var name = entry.name.replace('\\', '/')
                    while (name.startsWith("./")) name = name.substring(2)
                    if (name.isBlank() || name == ".") continue
                    val parts = name.split('/').filter { it.isNotEmpty() }
                    require(parts.isNotEmpty() && !name.startsWith("/") &&
                        !name.matches(Regex("^[A-Za-z]:.*")) && parts.none { it == ".." || it == "." }) {
                        "Unsafe path in runtime archive."
                    }
                    val relative = if (stripTopDirectory) {
                        require(parts.size >= 2 || entry.isDirectory) { "Unexpected archive top-level layout." }
                        parts.drop(1).joinToString("/")
                    } else parts.joinToString("/")
                    if (relative.isBlank()) continue
                    val output = File(staging, relative).canonicalFile
                    require(output.path.startsWith(staging.canonicalPath + File.separator)) {
                        "Archive entry escaped runtime staging."
                    }
                    val outParent = output.parentFile
                    if (outParent != null && !outParent.exists()) require(outParent.mkdirs()) {
                        "Cannot create runtime directory."
                    }
                    when {
                        entry.isDirectory -> {
                            if (!output.exists()) require(output.mkdirs()) { "Cannot create runtime directory." }
                            runCatching { Os.chmod(output.path, entry.mode and 0x1FF) }
                        }
                        entry.isSymbolicLink -> {
                            val link = entry.linkName
                            require(link.isNotBlank() && !link.startsWith("/")) {
                                "Absolute or empty symlink in runtime archive is not accepted."
                            }
                            val target = File(output.parentFile, link).canonicalFile
                            require(target.path == staging.canonicalPath ||
                                target.path.startsWith(staging.canonicalPath + File.separator)) {
                                "Runtime archive symlink escapes staging."
                            }
                            Os.symlink(link, output.path)
                        }
                        entry.isFile -> {
                            FileOutputStream(output).buffered().use { sink ->
                                while (true) {
                                    val count = tar.read(buffer)
                                    if (count < 0) break
                                    expanded += count
                                    require(expanded <= maxExpandedBytes) {
                                        "Expanded runtime package exceeds its safety limit."
                                    }
                                    sink.write(buffer, 0, count)
                                }
                            }
                            Os.chmod(output.path, entry.mode and 0x1FF)
                        }
                        else -> throw IllegalArgumentException("Unsupported special archive entry: " + entry.name)
                    }
                }
            }
            require(File(staging, requiredRelativePath).exists()) {
                "Archive is missing required runtime file: " + requiredRelativePath
            }
            if (dest.exists()) require(dest.renameTo(backup)) { "Cannot back up previous runtime package." }
            if (!staging.renameTo(dest)) {
                if (backup.exists()) backup.renameTo(dest)
                throw IllegalStateException("Cannot activate runtime package.")
            }
            backup.deleteRecursively()
            return Result(dest, expanded)
        } catch (error: Exception) {
            staging.deleteRecursively()
            if (!dest.exists() && backup.exists()) backup.renameTo(dest)
            throw error
        } finally {
            staging.deleteRecursively()
        }
    }
}
