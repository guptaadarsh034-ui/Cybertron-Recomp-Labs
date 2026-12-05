package com.cybertron.recomplabs

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.documentfile.provider.DocumentFile
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var findingsCard: LinearLayout
    private val prefs by lazy { getSharedPreferences("cybertron_recomp", MODE_PRIVATE) }
    private val pickFolderRequest = 4102
    private external fun nativeVulkanReport(): String

    companion object {
        init { System.loadLibrary("vulkan_probe") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = 0xFF080D16.toInt()
        val surface = 0xFF121D2A.toInt()
        val text = 0xFFEAF1F8.toInt()
        val muted = 0xFF9AAABD.toInt()
        val cyan = 0xFF55D9D0.toInt()
        val orange = 0xFFFFBD69.toInt()
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.setBackgroundColor(bg)

        fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                this.text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            }
        fun card() = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = GradientDrawable().apply {
                setColor(surface)
                cornerRadius = dp(14).toFloat()
            }
        }
        fun addGap(parent: LinearLayout, child: View, bottom: Int) {
            parent.addView(child, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(bottom) })
        }

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(bg)
        }
        addGap(content, label("CYBERTRON RECOMP LABS", 24f, text, true), 8)
        addGap(content, label("PC COMPATIBILITY • VERSION 0.14.0", 11f, cyan, true), 6)
        addGap(content, label("ANDROID ARM64 • EXPERIMENTAL RESEARCH", 12f, muted, true), 20)

        val status = card()
        addGap(status, label("DEVELOPMENT STATUS", 12f, cyan, true), 10)
        addGap(status, label("The Android app can now select a local game folder and inspect Windows executable headers.", 14f, text, true), 8)
        statusText = label("GAME EXECUTION: Not available yet. Wine, x86 translation and Direct3D 9 graphics integration are not included in this build.", 13f, orange, true)
        addGap(status, statusText, 0)
        addGap(content, status, 16)

        val importCard = card()
        addGap(importCard, label("LOCAL GAME FOLDER", 12f, cyan, true), 8)
        addGap(importCard, label("Choose the folder containing your own PC installation. The app only reads file names and executable headers; it does not upload, modify or package game files.", 13f, text), 12)
        val pickButton = Button(this).apply {
            this.text = "SELECT PC GAME FOLDER"
            setOnClickListener { openFolderPicker() }
        }
        addGap(importCard, pickButton, 10)
        addGap(content, importCard, 16)

        findingsCard = card()
        addGap(findingsCard, label("EXECUTABLE INSPECTION", 12f, cyan, true), 8)
        addGap(findingsCard, label("No game folder selected yet.", 13f, muted), 0)
        addGap(content, findingsCard, 16)

        val performance = card()
        addGap(performance, label("TARGET DEVICE", 12f, cyan, true), 8)
        addGap(performance, label("OPPO F29 5G • Snapdragon 6 Gen 1 • 8 GB RAM. Actual game performance and the 18–22 FPS goal remain unverified.", 13f, text), 0)
        addGap(content, performance, 16)

        val graphics = card()
        addGap(graphics, label("SYSTEM GRAPHICS DRIVER + RENDER TEST", 12f, cyan, true), 8)
        addGap(graphics, label(graphicsDriverReport(), 13f, text), 0)
        addGap(content, graphics, 16)

        val legal = card()
        addGap(legal, label("INDEPENDENT COMPONENTS", 12f, cyan, true), 8)
        addGap(legal, label("No original game files or proprietary GameHub files are included. Runtime components must be independently sourced and redistributed under their licences.", 13f, text), 0)
        addGap(content, legal, 16)

        val physx = card()
        addGap(physx, label("NVIDIA PHYSX LICENCE REVIEW", 12f, cyan, true), 8)
        addGap(physx, label(
            "The NVIDIA-published PhysX Driver EULA linked below lists PC/Mac, Xbox 360, Wii and PlayStation 3 as licensed platforms. Android is not listed in that document. This screen is a review acknowledgement only; it is not an NVIDIA signature, does not grant an Android licence, and does not authorize redistribution or installation of PhysX components.",
            13f, orange, true
        ), 10)
        val eulaButton = Button(this).apply {
            text = "OPEN NVIDIA PHYSX DRIVER EULA"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://developer.download.nvidia.com/PhysX/EULA/NVIDIA%20System%20Software.pdf"))
                runCatching { startActivity(intent) }
                    .onFailure { statusText.text = "Could not open the NVIDIA EULA link. Check your internet connection." }
            }
        }
        addGap(physx, eulaButton, 8)
        val reviewed = CheckBox(this).apply {
            text = "I have opened and reviewed the linked NVIDIA document. I understand that it does not establish Android usage rights."
            setTextColor(0xFFEAF1F8.toInt())
            textSize = 13f
            isChecked = prefs.getBoolean("physx_eula_review_ack_2008", false)
        }
        addGap(physx, reviewed, 8)
        val alreadyReviewed = prefs.getBoolean("physx_eula_review_ack_2008", false)
        val acknowledge = Button(this).apply {
            text = if (alreadyReviewed) "REVIEW ACKNOWLEDGED" else "SAVE REVIEW ACKNOWLEDGEMENT"
            isEnabled = false
            setOnClickListener {
                if (reviewed.isChecked) {
                    prefs.edit().putBoolean("physx_eula_review_ack_2008", true).apply()
                    text = "REVIEW ACKNOWLEDGED"
                    isEnabled = false
                    statusText.text = "PhysX EULA review acknowledgement saved. No PhysX component has been installed or enabled."
                }
            }
        }
        reviewed.setOnCheckedChangeListener { _, checked ->
            acknowledge.isEnabled = checked && !alreadyReviewed
        }
        if (!alreadyReviewed) acknowledge.isEnabled = reviewed.isChecked
        addGap(physx, acknowledge, 0)
        addGap(content, physx, 16)
        addGap(content, label("Explore. Experiment. Recompile.", 12f, muted, true), 0)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
            addView(content)
        }
        setContentView(scroll)

        prefs.getString("game_tree_uri", null)?.let { saved ->
            runCatching { inspectFolder(Uri.parse(saved)) }
                .onFailure { statusText.text = "Saved folder access expired. Please select the game folder again." }
        }
    }

    /** Runs a native Vulkan loader and physical-device query; never modifies system drivers. */
    private fun graphicsDriverReport(): String {
        val features = packageManager.systemAvailableFeatures.filter { it.name != null }.associate { it.name!! to it.version }
        val native = runCatching { nativeVulkanReport() }.getOrElse { "Native Vulkan probe failed: ${it.javaClass.simpleName}: ${it.message ?: "unknown"}" }
        return buildString {
            append("Android API: ").append(android.os.Build.VERSION.SDK_INT).append('\n')
            append("Supported ABIs: ").append(android.os.Build.SUPPORTED_ABIS.joinToString()).append('\n')
            append("Advertised Vulkan version: ").append(features["android.hardware.vulkan.version"] ?: "not advertised").append('\n')
            append("Advertised Vulkan level: ").append(features["android.hardware.vulkan.level"] ?: "not advertised").append('\n')
            append("Native Vulkan probe:\n").append(native).append('\n')
            append("Policy: system driver first; no system files are modified and no fallback driver is installed.")
        }
    }
    private fun openFolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, pickFolderRequest)
    }

    @Deprecated("Deprecated by Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickFolderRequest || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
        prefs.edit().putString("game_tree_uri", uri.toString()).apply()
        inspectFolder(uri)
    }

    private fun inspectFolder(uri: Uri) {
        val root = DocumentFile.fromTreeUri(this, uri)
            ?: throw IllegalStateException("Android could not open the selected folder.")
        val found = mutableListOf<DocumentFile>()
        fun walk(folder: DocumentFile, depth: Int) {
            if (depth > 4 || found.size >= 300) return
            folder.listFiles().forEach { item ->
                if (item.isDirectory) walk(item, depth + 1)
                else if (item.isFile && item.name?.endsWith(".exe", ignoreCase = true) == true) {
                    found.add(item)
                }
            }
        }
        walk(root, 0)
        val results = found.map { file ->
            val name = file.name ?: "unnamed.exe"
            "$name — ${inspectPe(file.uri)}"
        }
        renderFindings(root.name ?: "Selected folder", results)
    }

    private fun inspectPe(uri: Uri): String {
        return try {
            val descriptor = contentResolver.openFileDescriptor(uri, "r")
                ?: return "could not open file"
            descriptor.use { pfd ->
                FileInputStream(pfd.fileDescriptor).channel.use { channel ->
                    val dos = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN)
                    while (dos.hasRemaining() && channel.read(dos) > 0) { }
                    if (dos.hasRemaining()) return "file too small"
                    dos.flip()
                    if (dos.get(0) != 'M'.code.toByte() || dos.get(1) != 'Z'.code.toByte()) {
                        return "not a Windows PE executable"
                    }
                    val peOffset = dos.getInt(0x3C)
                    if (peOffset < 64 || peOffset > channel.size() - 26) return "invalid PE header"
                    channel.position(peOffset.toLong())
                    val header = ByteBuffer.allocate(26).order(ByteOrder.LITTLE_ENDIAN)
                    while (header.hasRemaining() && channel.read(header) > 0) { }
                    if (header.hasRemaining()) return "truncated PE header"
                    header.flip()
                    if (header.get().toInt() != 'P'.code || header.get().toInt() != 'E'.code ||
                        header.get().toInt() != 0 || header.get().toInt() != 0) {
                        return "invalid PE signature"
                    }
                    val machine = header.short.toInt() and 0xFFFF
                    header.position(24)
                    val optionalMagic = header.short.toInt() and 0xFFFF
                    when {
                        machine == 0x014C && optionalMagic == 0x010B -> "32-bit x86 Windows executable"
                        machine == 0x8664 && optionalMagic == 0x020B -> "64-bit x86-64 Windows executable"
                        machine == 0xAA64 && optionalMagic == 0x020B -> "ARM64 Windows executable"
                        else -> "PE detected (machine=0x${machine.toString(16)}, optional=0x${optionalMagic.toString(16)})"
                    }
                }
            }
        } catch (e: Exception) {
            "inspection failed: ${e.message ?: "unknown error"}"
        }
    }

    private fun renderFindings(folderName: String, results: List<String>) {
        findingsCard.removeAllViews()
        findingsCard.addView(TextView(this).apply {
            text = "Folder: $folderName"
            textSize = 13f
            setTextColor(0xFFEAF1F8.toInt())
        })
        if (results.isEmpty()) {
            findingsCard.addView(TextView(this).apply {
                text = "No .exe files found within the first four folder levels."
                textSize = 13f
                setTextColor(0xFFFFBD69.toInt())
            })
        } else {
            results.take(40).forEach { result ->
                findingsCard.addView(TextView(this).apply {
                    text = result
                    textSize = 12f
                    setTextColor(0xFFEAF1F8.toInt())
                    setPadding(0, 8, 0, 8)
                })
            }
            if (results.size > 40) findingsCard.addView(TextView(this).apply {
                text = "Showing first 40 of ${results.size} executables."
                textSize = 12f
                setTextColor(0xFF9AAABD.toInt())
            })
        }
        statusText.text = "FOLDER INSPECTED: ${results.size} Windows executable candidate(s) found. This is file analysis only; the game cannot launch until the compatibility runtime is integrated."
    }
}
