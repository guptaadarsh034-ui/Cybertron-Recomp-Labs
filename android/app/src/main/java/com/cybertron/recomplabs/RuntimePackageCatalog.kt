package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Small, pinned runtime package catalogue.
 *
 * Archives are fetched from an immutable Winlator source commit. The Git blob
 * object ID and exact byte count are checked before a package is accepted.
 * The APK contains no Wine/rootfs/Box64 archives; these remain separate downloads.
 */
internal object RuntimePackageCatalog {
    data class Spec(
        val id: String,
        val filename: String,
        val relativeUrl: String,
        val expectedSize: Long,
        val expectedGitBlobSha1: String
    )

    data class Downloaded(val file: File, val sha256: String, val bytes: Long)

    private const val SOURCE_COMMIT = "f8a211ce7fd776de9a2642b45d166016876eaa86"
    private const val RAW_BASE = "https://raw.githubusercontent.com/brunodev85/winlator-app/$SOURCE_COMMIT/"

    val ROOTFS = Spec(
        "rootfs",
        "rootfs.tzst",
        "app/src/main/assets/rootfs.tzst",
        65254618L,
        "3276da2f280707ccfded5dd76181e7bf7a53ec6e"
    )

    val BOX64 = Spec(
        "box64",
        "box64-0.4.4.tzst",
        "app/src/main/assets/box64/box64-0.4.4.tzst",
        4540371L,
        "c505bc89a765f1e259491730f3064772bfb5e00f"
    )

    fun download(context: Context, spec: Spec): Downloaded {
        require(spec.expectedGitBlobSha1.matches(Regex("[0-9a-f]{40}")))
        val folder = File(context.filesDir, "runtime/downloads")
        if (!folder.exists() && !folder.mkdirs()) {
            throw IllegalStateException("Cannot create runtime download directory.")
        }
        val destination = File(folder, spec.filename)
        val temporary = File(folder, spec.filename + ".part")
        temporary.delete()

        val gitSha1 = MessageDigest.getInstance("SHA-1")
        val sha256 = MessageDigest.getInstance("SHA-256")
        gitSha1.update(("blob " + spec.expectedSize + "\u0000").toByteArray(Charsets.US_ASCII))

        val connection = (URL(RAW_BASE + spec.relativeUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20000
            readTimeout = 60000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Cybertron-Recomp-Labs/0.18")
        }

        try {
            connection.connect()
            require(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "Runtime source returned HTTP " + connection.responseCode
            }
            var received = 0L
            connection.inputStream.use { input ->
                FileOutputStream(temporary).buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        received += count
                        require(received <= spec.expectedSize) { "Runtime archive is larger than its pinned size." }
                        gitSha1.update(buffer, 0, count)
                        sha256.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            }
            require(received == spec.expectedSize) {
                "Runtime archive size mismatch: expected " + spec.expectedSize + ", received " + received
            }
            val actualGitSha = gitSha1.digest().joinToString("") { "%02x".format(it) }
            require(actualGitSha == spec.expectedGitBlobSha1) {
                "Runtime archive does not match the pinned upstream Git object."
            }
            if (destination.exists()) destination.delete()
            require(temporary.renameTo(destination)) { "Cannot finalize downloaded runtime archive." }
            val actualSha256 = sha256.digest().joinToString("") { "%02x".format(it) }
            return Downloaded(destination, actualSha256, received)
        } catch (error: Exception) {
            temporary.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }
}
