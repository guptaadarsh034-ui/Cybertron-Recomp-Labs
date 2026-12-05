package com.cybertron.recomplabs

import android.content.Context
import android.system.Os
import com.github.luben.zstd.ZstdInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.Paths
import java.security.MessageDigest

/** Safely overlays a verified tar.zst component onto an installed Linux rootfs. */
internal object RuntimeOverlayInstaller {
    data class Result(val directory: File, val sha256: String, val bytesWritten: Long)

    fun install(
        context: Context,
        archive: File,
        expectedSha256: String,
        requiredRelativePath: String? = null,
        maxExpandedBytes: Long = 2L * 1024L * 1024L * 1024L
    ): Result {
        require(expectedSha256.matches(Regex("[0-9a-fA-F]{64}")))
        require(requiredRelativePath == null || (requiredRelativePath.isNotBlank() && !requiredRelativePath.startsWith("/") &&
            requiredRelativePath.split('/').none { it == ".." || it == "." }))
        require(archive.isFile && archive.length() > 0L)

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
            "Runtime component SHA-256 does not match the verified download."
        }

        val runtime = File(context.filesDir, "runtime").canonicalFile
        val root = File(runtime, "rootfs").canonicalFile
        require(root.isDirectory && File(root, "usr").isDirectory) {
            "Install the Linux root filesystem before installing this component."
        }
        val staging = File(runtime, ".overlay-staging")
        val backup = File(runtime, ".overlay-backup")
        staging.deleteRecursively()
        backup.deleteRecursively()
        if (!staging.mkdirs()) throw IllegalStateException("Cannot create component staging directory.")

        var expanded = 0L
        try {
            TarArchiveInputStream(ZstdInputStream(FileInputStream(archive).buffered())).use { tar ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val entry = tar.nextTarEntry ?: break
                    var name = entry.name.replace('\\', '/')
                    while (name.startsWith("./")) name = name.substring(2)
                    if (name.isBlank() || name == ".") continue
                    require(!name.startsWith("/") && !name.matches(Regex("^[A-Za-z]:.*")) &&
                        name.split('/').none { it == ".." || it == "." }) {
                        "Unsafe path in runtime component archive."
                    }
                    val output = File(staging, name).canonicalFile
                    require(output.path.startsWith(staging.canonicalPath + File.separator)) {
                        "Component archive entry escaped staging directory."
                    }
                    val parent = output.parentFile
                    if (parent != null && !parent.exists() && !parent.mkdirs()) {
                        throw IllegalStateException("Cannot create component directory.")
                    }
                    when {
                        entry.isDirectory -> {
                            if (!output.exists() && !output.mkdirs()) {
                                throw IllegalStateException("Cannot create component directory.")
                            }
                            runCatching { Os.chmod(output.path, entry.mode and 0x1FF) }
                        }
                        entry.isSymbolicLink -> {
                            val link = entry.linkName
                            require(link.isNotBlank())
                            val target = if (link.startsWith("/")) {
                                File(staging, link.removePrefix("/"))
                            } else File(output.parentFile, link)
                            val canonicalTarget = target.canonicalFile
                            require(canonicalTarget.path == staging.canonicalPath ||
                                canonicalTarget.path.startsWith(staging.canonicalPath + File.separator)) {
                                "Component symlink escapes staging directory."
                            }
                            val stored = if (link.startsWith("/")) {
                                Paths.get(output.parentFile!!.canonicalPath)
                                    .relativize(Paths.get(canonicalTarget.path)).toString()
                            } else link
                            Os.symlink(stored, output.path)
                        }
                        entry.isFile -> {
                            FileOutputStream(output).buffered().use { sink ->
                                while (true) {
                                    val count = tar.read(buffer)
                                    if (count < 0) break
                                    expanded += count
                                    require(expanded <= maxExpandedBytes) {
                                        "Expanded component exceeds its safety limit."
                                    }
                                    sink.write(buffer, 0, count)
                                }
                            }
                            Os.chmod(output.path, entry.mode and 0x1FF)
                        }
                        else -> throw IllegalArgumentException("Unsupported special tar entry: " + entry.name)
                    }
                }
            }
            if (requiredRelativePath != null) require(File(staging, requiredRelativePath).isFile) {
                "Component archive did not contain " + requiredRelativePath
            }
            mergeTree(staging, root, backup)
            if (requiredRelativePath != null) require(File(root, requiredRelativePath).isFile) {
                "Component overlay did not activate its required executable."
            }
            backup.deleteRecursively()
            return Result(root, actualHash, expanded)
        } catch (error: Exception) {
            staging.deleteRecursively()
            rollback(root, backup)
            throw error
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun mergeTree(source: File, root: File, backup: File) {
        val changed = mutableListOf<File>()
        try {
            fun merge(current: File, relative: String) {
                val children = current.listFiles() ?: return
                for (child in children) {
                    val rel = if (relative.isEmpty()) child.name else relative + "/" + child.name
                    val target = File(root, rel)
                    val canonicalTarget = target.canonicalFile
                    require(canonicalTarget.path.startsWith(root.canonicalPath + File.separator)) {
                        "Component overlay target escaped Linux rootfs."
                    }
                    val isLink = Files.isSymbolicLink(child.toPath())
                    if (child.isDirectory && !isLink) {
                        if (target.exists() && (!target.isDirectory || Files.isSymbolicLink(target.toPath()))) {
                            moveToBackup(target, backup, rel)
                            changed.add(target)
                        }
                        if (!target.exists()) {
                            require(target.mkdirs()) { "Cannot create rootfs overlay directory." }
                            changed.add(target)
                        }
                        merge(child, rel)
                    } else {
                        if (target.exists() || Files.isSymbolicLink(target.toPath())) {
                            moveToBackup(target, backup, rel)
                        }
                        target.parentFile?.let { if (!it.exists()) require(it.mkdirs()) }
                        require(child.renameTo(target)) { "Cannot activate component file: " + rel }
                        changed.add(target)
                    }
                }
            }
            merge(source, "")
        } catch (error: Exception) {
            changed.asReversed().forEach { it.deleteRecursively() }
            restoreBackup(root, backup)
            throw error
        }
    }

    private fun moveToBackup(target: File, backup: File, relative: String) {
        val saved = File(backup, relative)
        saved.parentFile?.let { if (!it.exists()) require(it.mkdirs()) }
        require(target.renameTo(saved)) { "Cannot back up existing rootfs file: " + relative }
    }

    private fun rollback(root: File, backup: File) {
        if (!backup.exists()) return
        restoreBackup(root, backup)
        backup.deleteRecursively()
    }

    private fun restoreBackup(root: File, backup: File) {
        if (!backup.exists()) return
        fun restore(folder: File, relative: String) {
            folder.listFiles()?.forEach { item ->
                val rel = if (relative.isEmpty()) item.name else relative + "/" + item.name
                val target = File(root, rel)
                if (item.isDirectory && !Files.isSymbolicLink(item.toPath())) {
                    if (!target.exists()) target.mkdirs()
                    restore(item, rel)
                } else {
                    target.parentFile?.let { if (!it.exists()) it.mkdirs() }
                    if (target.exists() || Files.isSymbolicLink(target.toPath())) target.deleteRecursively()
                    item.renameTo(target)
                }
            }
        }
        restore(backup, "")
    }
}
