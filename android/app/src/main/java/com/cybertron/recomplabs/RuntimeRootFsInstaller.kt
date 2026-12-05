package com.cybertron.recomplabs

import android.content.Context
import android.system.Os
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import com.github.luben.zstd.ZstdInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Paths
import java.security.MessageDigest

/** Installs a SHA-256-pinned Linux rootfs tar.zst in private app storage. */
internal object RuntimeRootFsInstaller {
    data class Result(val directory: File, val sha256: String, val bytesWritten: Long)

    fun install(
        context: Context,
        archive: File,
        expectedSha256: String,
        maxExpandedBytes: Long = 6L * 1024L * 1024L * 1024L,
        onProgress: ((String) -> Unit)? = null
    ): Result {
        require(expectedSha256.matches(Regex("[0-9a-fA-F]{64}"))) {
            "A trusted SHA-256 digest is required before installing a root filesystem."
        }
        require(archive.isFile && archive.length() > 0L) { "Root filesystem archive is missing or empty." }

        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(archive).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
        require(actualHash.equals(expectedSha256, ignoreCase = true)) {
            "Root filesystem SHA-256 does not match the supplied trusted digest."
        }

        val runtimeRoot = File(context.filesDir, "runtime").canonicalFile
        if (!runtimeRoot.exists() && !runtimeRoot.mkdirs()) {
            throw IllegalStateException("Cannot create private runtime directory.")
        }
        val destination = File(runtimeRoot, "rootfs").canonicalFile
        require(destination.parentFile == runtimeRoot) { "Root filesystem destination escaped runtime storage." }
        val staging = File(runtimeRoot, ".rootfs-staging")
        val backup = File(runtimeRoot, ".rootfs-backup")
        staging.deleteRecursively()
        backup.deleteRecursively()
        if (!staging.mkdirs()) throw IllegalStateException("Cannot create rootfs staging directory.")

        var expanded = 0L
        var entriesProcessed = 0
        try {
            onProgress?.invoke("Checking rootfs archive integrity…")
            TarArchiveInputStream(ZstdInputStream(FileInputStream(archive).buffered())).use { tar ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val entry = tar.nextTarEntry ?: break
                    var name = entry.name.replace('\\', '/')
                    while (name.startsWith("./")) name = name.substring(2)
                    if (name.isBlank() || name == ".") continue
                    require(!name.startsWith("/") && !name.matches(Regex("^[A-Za-z]:.*")) &&
                        name.split('/').none { it == ".." || it == "." }) {
                        "Unsafe path in root filesystem archive."
                    }
                    val output = File(staging, name).canonicalFile
                    require(output.path.startsWith(staging.canonicalPath + File.separator) ||
                        output == staging) { "Root filesystem entry escaped staging directory." }
                    entriesProcessed++
                    if (entriesProcessed == 1 || entriesProcessed % 100 == 0) {
                        onProgress?.invoke("Extracting Linux rootfs: $entriesProcessed entries, ${expanded / (1024L * 1024L)} MiB written…")
                    }
                    val parent = output.parentFile
                    if (parent != null) {
                        require(parent.canonicalPath.startsWith(staging.canonicalPath)) {
                            "Root filesystem parent traverses outside staging storage."
                        }
                        if (!parent.exists() && !parent.mkdirs()) {
                            throw IllegalStateException("Cannot create root filesystem directory.")
                        }
                    }

                    when {
                        entry.isDirectory -> {
                            if (!output.exists() && !output.mkdirs()) {
                                throw IllegalStateException("Cannot create root filesystem directory.")
                            }
                            runCatching { Os.chmod(output.path, entry.mode and 0x1FF) }
                        }
                        entry.isSymbolicLink -> {
                            val linkName = entry.linkName
                            require(linkName.isNotBlank()) { "Empty root filesystem symlink target." }
                            val target = if (linkName.startsWith("/")) {
                                File(staging, linkName.removePrefix("/"))
                            } else {
                                File(output.parentFile, linkName)
                            }.canonicalFile
                            require(target.path == staging.canonicalPath ||
                                target.path.startsWith(staging.canonicalPath + File.separator)) {
                                "Root filesystem symlink points outside its guest root."
                            }
                            val storedTarget = if (linkName.startsWith("/")) {
                                Paths.get(output.parentFile!!.canonicalPath)
                                    .relativize(Paths.get(target.path)).toString()
                            } else linkName
                            Os.symlink(storedTarget, output.path)
                        }
                        entry.isLink -> {
                            // POSIX tar hard-link names are rooted at the archive root.
                            val linkName = entry.linkName.replace('\\', '/').removePrefix("./")
                            require(linkName.isNotBlank() && !linkName.startsWith("/") &&
                                !linkName.split('/').any { it == ".." || it == "." }) {
                                "Unsafe hard-link target in root filesystem archive."
                            }
                            val target = File(staging, linkName).canonicalFile
                            require(target.path.startsWith(staging.canonicalPath + File.separator) &&
                                target.exists() && target.isFile) {
                                "Root filesystem hard-link target is missing or outside staging."
                            }
                            Os.link(target.path, output.path)
                        }
                        entry.isFile -> {
                            FileOutputStream(output).buffered().use { sink ->
                                while (true) {
                                    val count = tar.read(buffer)
                                    if (count < 0) break
                                    expanded += count
                                    require(expanded <= maxExpandedBytes) {
                                        "Expanded root filesystem exceeds the safety limit."
                                    }
                                    sink.write(buffer, 0, count)
                                }
                            }
                            Os.chmod(output.path, entry.mode and 0x1FF)
                        }
                        else -> throw IllegalArgumentException(
                            "Unsupported special tar entry: " + entry.name +
                                " (device, FIFO or hard link)."
                        )
                    }
                }
            }
            onProgress?.invoke("Validating extracted Linux rootfs…")
            require(File(staging, "usr").isDirectory || File(staging, "bin").exists()) {
                "Archive did not produce a recognizable Linux root filesystem."
            }
            if (destination.exists() && !destination.renameTo(backup)) {
                throw IllegalStateException("Cannot preserve the previous root filesystem.")
            }
            if (!staging.renameTo(destination)) {
                if (backup.exists()) backup.renameTo(destination)
                throw IllegalStateException("Cannot activate the new root filesystem.")
            }
            backup.deleteRecursively()
            onProgress?.invoke("Linux rootfs activation completed.")
            return Result(destination, actualHash, expanded)
        } catch (error: Exception) {
            staging.deleteRecursively()
            if (!destination.exists() && backup.exists()) backup.renameTo(destination)
            throw error
        }
    }
}
