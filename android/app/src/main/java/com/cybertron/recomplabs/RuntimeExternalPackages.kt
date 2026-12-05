package com.cybertron.recomplabs

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads pinned, externally distributed compatibility packages.
 * These archives are staged only; extraction and execution are separate verified steps.
 */
internal object RuntimeExternalPackages {
    data class Spec(
        val id: String,
        val filename: String,
        val url: String,
        val expectedBytes: Long,
        val sha256: String
    )

    data class Result(val file: File, val bytes: Long, val sha256: String)

    // Android NDK-built ARM64 PRoot package; archive SHA-256 is published by GitHub Releases.
    val PROOT_ANDROID = Spec(
        id = "proot-android",
        filename = "proot-aarch64.zip",
        url = "https://github.com/ahmed-alnassif/proot/releases/download/v26.10.08-a179d3e/proot-aarch64.zip",
        expectedBytes = 118221L,
        sha256 = "d621d71fb68bf07accbada37ffc4208cf4a963eed70916ee68f848cbd9555cc3"
    )

    val WINE_WOW64 = Spec(
        id = "wine-wow64",
        filename = "wine-11.23-amd64-wow64.tar.xz",
        url = "https://github.com/Kron4ek/Wine-Builds/releases/download/11.23/wine-11.23-amd64-wow64.tar.xz",
        expectedBytes = 98499932L,
        sha256 = "9f5cda8a0f5f8ca0e08337fd133952ae49f0eddf9f63a6879ccec47cdfcc294d"
    )

    val DXVK = Spec(
        id = "dxvk",
        filename = "dxvk-3.2.tar.gz",
        url = "https://github.com/doitsujin/dxvk/releases/download/v3.2/dxvk-3.2.tar.gz",
        expectedBytes = 18662088L,
        sha256 = "17449ed21602377971289eb2984750699825ac1bac3bbfa2426b2bba0f355692"
    )

    fun download(context: Context, spec: Spec): Result {
        require(spec.sha256.matches(Regex("[0-9a-f]{64}")))
        val folder = File(context.filesDir, "runtime/downloads")
        require(folder.exists() || folder.mkdirs()) { "Cannot create runtime download directory." }
        val destination = File(folder, spec.filename)
        val temporary = File(folder, spec.filename + ".part")
        var lastError: Exception? = null

        for (attempt in 1..3) {
            temporary.delete()
            val digest = MessageDigest.getInstance("SHA-256")
            var connection: HttpURLConnection? = null
            try {
                var current = URL(spec.url)
                var redirects = 0
                while (true) {
                    connection = (current.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 30000
                        readTimeout = 180000
                        instanceFollowRedirects = false
                        useCaches = false
                        setRequestProperty("User-Agent", "Cybertron-Recomp-Labs/0.19 Android")
                        setRequestProperty("Accept", "application/octet-stream")
                        setRequestProperty("Connection", "close")
                    }
                    connection.connect()
                    val code = connection.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        val location = connection.getHeaderField("Location")
                            ?: throw IllegalStateException("Package server returned a redirect without a target.")
                        connection.disconnect()
                        connection = null
                        redirects++
                        require(redirects <= 8) { "Too many package download redirects." }
                        current = URL(current, location)
                        continue
                    }
                    require(code == HttpURLConnection.HTTP_OK) {
                        "Package server returned HTTP " + code
                    }
                    break
                }

                var received = 0L
                connection!!.inputStream.use { input ->
                    FileOutputStream(temporary).buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            received += count
                            require(received <= spec.expectedBytes) { "Package exceeded its pinned size." }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                        }
                    }
                }
                require(received == spec.expectedBytes) {
                    "Package size mismatch: expected " + spec.expectedBytes + ", received " + received
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                require(actual == spec.sha256) { "Package SHA-256 verification failed." }
                if (destination.exists()) require(destination.delete()) { "Cannot replace previous package." }
                require(temporary.renameTo(destination)) { "Cannot finalize downloaded package." }
                return Result(destination, received, actual)
            } catch (error: Exception) {
                lastError = error
                temporary.delete()
                if (error is IllegalArgumentException || error is IllegalStateException) throw error
                if (attempt < 3) Thread.sleep(1200L * attempt)
            } finally {
                connection?.disconnect()
            }
        }
        throw IllegalStateException(
            "Download failed after 3 attempts: " + (lastError?.message ?: "network connection failed"),
            lastError
        )
    }
}
