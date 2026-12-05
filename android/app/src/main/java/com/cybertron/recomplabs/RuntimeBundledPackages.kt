package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Copies runtime archives embedded in the APK to cache, verifies their pinned
 * upstream identity, and returns them to the existing safe extractors.
 * No runtime archive is downloaded by the app.
 */
internal object RuntimeBundledPackages {
    data class Archive(val file: File, val sha256: String, val bytes: Long)

    private fun copyVerified(
        context: Context,
        assetPath: String,
        filename: String,
        expectedBytes: Long,
        expectedGitBlobSha1: String? = null,
        expectedSha256: String? = null
    ): Archive {
        require(expectedGitBlobSha1 != null || expectedSha256 != null) {
            "A pinned package digest is required."
        }
        val folder = File(context.cacheDir, "bundled-runtime")
        require(folder.exists() || folder.mkdirs()) { "Cannot create bundled runtime cache." }
        val destination = File(folder, filename)
        val temporary = File(folder, filename + ".part")
        temporary.delete()

        val sha256 = MessageDigest.getInstance("SHA-256")
        val gitSha1 = expectedGitBlobSha1?.let {
            require(it.matches(Regex("[0-9a-f]{40}")))
            MessageDigest.getInstance("SHA-1").apply {
                update(("blob " + expectedBytes + "\u0000").toByteArray(Charsets.US_ASCII))
            }
        }

        try {
            var copied = 0L
            context.assets.open(assetPath).buffered().use { input ->
                FileOutputStream(temporary).buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= expectedBytes) { "$filename is larger than its pinned size." }
                        sha256.update(buffer, 0, count)
                        gitSha1?.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            }
            require(copied == expectedBytes) {
                "$filename size mismatch: expected $expectedBytes bytes, found $copied."
            }
            val actualSha256 = sha256.digest().joinToString("") { "%02x".format(it) }
            expectedSha256?.let {
                require(actualSha256.equals(it, ignoreCase = true)) {
                    "$filename SHA-256 verification failed."
                }
            }
            expectedGitBlobSha1?.let {
                val actual = gitSha1!!.digest().joinToString("") { byte -> "%02x".format(byte) }
                require(actual == it) { "$filename does not match its pinned upstream Git object." }
            }
            if (destination.exists()) require(destination.delete()) { "Cannot replace cached $filename." }
            require(temporary.renameTo(destination)) { "Cannot finalize bundled $filename." }
            return Archive(destination, actualSha256, copied)
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    fun rootfs(context: Context) = copyVerified(
        context, "runtime/rootfs.tzst", "rootfs.tzst",
        RuntimePackageCatalog.ROOTFS.expectedSize,
        expectedGitBlobSha1 = RuntimePackageCatalog.ROOTFS.expectedGitBlobSha1
    )

    fun box64(context: Context) = copyVerified(
        context, "runtime/box64-0.4.4.tzst", "box64-0.4.4.tzst",
        RuntimePackageCatalog.BOX64.expectedSize,
        expectedGitBlobSha1 = RuntimePackageCatalog.BOX64.expectedGitBlobSha1
    )

    fun rootfsPatches(context: Context) = copyVerified(
        context, "runtime/rootfs_patches.tzst", "rootfs_patches.tzst",
        4174031L,
        expectedGitBlobSha1 = "5d2ce398eb79f425da09a31e5cd47550df9b8884"
    )

    fun installBox64Config(context: Context) {
        val archive = copyVerified(
            context, "runtime/default.box64rc", "default.box64rc",
            2893L,
            expectedGitBlobSha1 = "c4e0f60ed7787f060d36697f0522c02a6c978b28"
        )
        try {
            val root = File(context.filesDir, "runtime/rootfs").canonicalFile
            require(File(root, "usr").isDirectory) { "Install the Linux rootfs before the Box64 configuration." }
            val destination = File(root, "etc/config.box64rc").canonicalFile
            require(destination.path.startsWith(root.path + File.separator)) { "Box64 configuration escaped the Linux rootfs." }
            require(destination.parentFile?.exists() == true || destination.parentFile?.mkdirs() == true) {
                "Cannot create the Box64 configuration directory."
            }
            archive.file.copyTo(destination, overwrite = true)
        } finally {
            archive.file.delete()
        }
    }

    fun wine(context: Context) = copyVerified(
        context, "runtime/wine-11.23-amd64-wow64.tar.xz",
        RuntimeExternalPackages.WINE_WOW64.filename,
        RuntimeExternalPackages.WINE_WOW64.expectedBytes,
        expectedSha256 = RuntimeExternalPackages.WINE_WOW64.sha256
    )

    fun dxvk(context: Context) = copyVerified(
        context, "runtime/dxvk-3.2.archive",
        RuntimeExternalPackages.DXVK.filename,
        RuntimeExternalPackages.DXVK.expectedBytes,
        expectedSha256 = RuntimeExternalPackages.DXVK.sha256
    )
}
