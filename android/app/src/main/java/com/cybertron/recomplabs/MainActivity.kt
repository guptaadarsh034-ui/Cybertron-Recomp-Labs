package com.cybertron.recomplabs

import android.app.Activity
import android.app.AlertDialog
import android.text.InputType
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import java.io.File
import java.security.MessageDigest
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.util.Log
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
    private val pickPhysxRequest = 4103
    private val pickWfcSetupRequest = 4104
    private val pickRootFsRequest = 4105
    private lateinit var rootFsInfoText: TextView
    private lateinit var physxInfoText: TextView
    private lateinit var wfcSetupInfoText: TextView
    private var runtimeInstallInProgress = false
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
        addGap(content, label("WFC PC COMPATIBILITY • VERSION 0.22.3", 11f, cyan, true), 6)
        addGap(content, label("ANDROID ARM64 • EXPERIMENTAL RESEARCH", 12f, muted, true), 20)

        val status = card()
        addGap(status, label("DEVELOPMENT STATUS", 12f, cyan, true), 10)
        addGap(status, label("The Android app can now select a local game folder and inspect Windows executable headers.", 14f, text, true), 8)
        statusText = label("GAME EXECUTION: Experimental runtime packages are installable. Windows launch, graphics, audio and input are not yet verified.", 13f, orange, true)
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
        addGap(content, Button(this).apply { this.text = "OPEN TOUCH CONTROLS — KEYBOARD / MOUSE / GAMEPAD"; setOnClickListener { startActivity(Intent(this@MainActivity, TouchControlsActivity::class.java)) } }, 16)

        val legal = card()
        addGap(legal, label("INDEPENDENT COMPONENTS", 12f, cyan, true), 8)
        addGap(legal, label("No original game files or proprietary GameHub files are included. Runtime components must be independently sourced and redistributed under their licences.", 13f, text), 0)
        addGap(content, legal, 16)

        val wfcSetup = card()
        addGap(wfcSetup, label("WFC WINDOWS SETUP LAUNCHER", 12f, cyan, true), 8)
        addGap(wfcSetup, label("Import your own Transformers: War for Cybertron setup.exe here. This accepts a Windows PE installer launcher independently of the PhysX-only importer. InstallShield installers may also need their original CAB/MSI data files beside setup.exe. Importing stores the file only; it does not execute or install the game or PhysX.", 13f, text), 10)
        val pickWfcSetup = Button(this).apply {
            this.text = "IMPORT WFC SETUP.EXE"
            setOnClickListener { openWfcSetupPicker() }
        }
        addGap(wfcSetup, pickWfcSetup, 8)
        wfcSetupInfoText = label(savedWfcSetupSummary(), 12f, muted)
        addGap(wfcSetup, wfcSetupInfoText, 0)
        addGap(content, wfcSetup, 16)

        val physx = card()
        addGap(physx, label("PHYSX WINDOWS INSTALLER", 12f, cyan, true), 8)
        addGap(physx, label("Select the PhysX installer from your own game installation. Cybertron will copy it into private app storage and calculate its SHA-256 hash. This does not run the installer automatically. Run it only after the Linux, PRoot, Box64, Wine and guest display/input layers have passed their checks.", 13f, text), 10)
        val pickPhysx = Button(this).apply {
            this.text = "IMPORT PHYSX SETUP.EXE"
            setOnClickListener { openPhysxPicker() }
        }
        addGap(physx, pickPhysx, 8)
        physxInfoText = label(savedPhysxSummary(), 12f, muted)
        addGap(physx, physxInfoText, 0)
        addGap(content, physx, 16)

        val runtime = card()
        addGap(runtime, label("WINDOWS RUNTIME INVENTORY", 12f, cyan, true), 10)
        addGap(runtime, label(
            RuntimeInventory.inspect(this).joinToString("\n\n") { item ->
                "${item.title} — ${item.state}\n${item.detail}"
            }, 12f, text
        ), 0)
        addGap(content, runtime, 16)

        val rootFsCard = card()
        addGap(rootFsCard, label("LINUX ROOT FILESYSTEM (.TAR.ZST)", 12f, cyan, true), 8)
        addGap(rootFsCard, label(
            "The APK includes the pinned ARM64 Linux rootfs, Box64, Wine WOW64 and DXVK archives. Install each bundled package into private app storage below. The archives are integrity-checked before extraction; Windows execution still requires a successful device-side runtime self-check.",
            13f, text
        ), 10)
        val pickRootFs = Button(this).apply {
            this.text = "IMPORT VERIFIED ROOTFS"
            setOnClickListener { openRootFsPicker() }
        }
        addGap(rootFsCard, pickRootFs, 8)
        rootFsInfoText = label(savedRootFsSummary(), 12f, muted)
        addGap(rootFsCard, rootFsInfoText, 0)
        val downloadRootFsButton = Button(this).apply {
            this.text = "INSTALL BUNDLED LINUX ROOTFS (~65 MB)"
            setOnClickListener { downloadAndInstallRootFs() }
        }
        addGap(rootFsCard, downloadRootFsButton, 8)
        val downloadBox64Button = Button(this).apply {
            this.text = "INSTALL BUNDLED BOX64 (~4.5 MB)"
            setOnClickListener { downloadAndInstallBox64() }
        }
        addGap(rootFsCard, downloadBox64Button, 8)
        val wineDownloadButton = Button(this).apply {
            this.text = "INSTALL BUNDLED WINE WOW64 11.23 (~98.5 MB)"
            setOnClickListener { downloadAndInstallExternalRuntime(RuntimeExternalPackages.WINE_WOW64) }
        }
        addGap(rootFsCard, wineDownloadButton, 8)
        val dxvkDownloadButton = Button(this).apply {
            this.text = "INSTALL BUNDLED DXVK 3.2 (~18.7 MB)"
            setOnClickListener { downloadAndInstallExternalRuntime(RuntimeExternalPackages.DXVK) }
        }
        addGap(rootFsCard, dxvkDownloadButton, 8)
        val installAllRuntimeButton = Button(this).apply {
            this.text = "INSTALL ALL BUNDLED RUNTIME COMPONENTS"
            setOnClickListener { installCompleteBundledRuntime() }
        }
        addGap(rootFsCard, installAllRuntimeButton, 8)
        val wineCheckButton = Button(this).apply {
            this.text = "RUN 3-STAGE LINUX / BOX64 / WINE TEST"
            setOnClickListener { runWineVersionCheck() }
        }
        addGap(rootFsCard, wineCheckButton, 8)
        addGap(content, rootFsCard, 16)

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
    private fun downloadAndInstallRootFs() {
        if (runtimeInstallInProgress) {
            rootFsInfoText.text = "A runtime installation is already running."
            return
        }
        runtimeInstallInProgress = true
        rootFsInfoText.text = "Preparing the embedded Linux rootfs…"
        statusText.text = "ROOTFS INSTALLATION STARTED. Keep the app open."
        Thread {
            var packageFile: RuntimeBundledPackages.Archive? = null
            var patchFile: RuntimeBundledPackages.Archive? = null
            try {
                packageFile = RuntimeBundledPackages.rootfs(this)
                val installed = RuntimeRootFsInstaller.install(
                    this, packageFile.file, packageFile.sha256
                ) { message ->
                    runOnUiThread { rootFsInfoText.text = message }
                }
                packageFile.file.delete()
                packageFile = null

                runOnUiThread { rootFsInfoText.text = "Rootfs extracted. Applying upstream compatibility patches…" }
                patchFile = RuntimeBundledPackages.rootfsPatches(this)
                RuntimeOverlayInstaller.install(this, patchFile.file, patchFile.sha256, null)
                patchFile.file.delete()
                patchFile = null

                runOnUiThread {
                    rootFsInfoText.text = "Linux rootfs installed and patched. " +
                        installed.bytesWritten + " expanded bytes; SHA-256 " + installed.sha256
                    statusText.text = "LINUX ROOTFS INSTALLED. Next install Box64."
                    runtimeInstallInProgress = false
                }
            } catch (error: Throwable) {
                Log.e("CybertronRuntime", "Rootfs installation failed", error)
                runOnUiThread {
                    val detail = error.message ?: error.javaClass.simpleName
                    rootFsInfoText.text = "Rootfs installation failed (${error.javaClass.simpleName}): $detail"
                    statusText.text = "ROOTFS INSTALLATION FAILED. Previous installed rootfs was preserved when possible."
                    runtimeInstallInProgress = false
                }
            } finally {
                packageFile?.file?.delete()
                patchFile?.file?.delete()
            }
        }.start()
    }

    private fun downloadAndInstallBox64() {
        rootFsInfoText.text = "Copying and verifying Box64 embedded in this APK…"
        Thread {
            try {
                val packageFile = RuntimeBundledPackages.box64(this)
                val installed = RuntimeOverlayInstaller.install(
                    this, packageFile.file, packageFile.sha256, "usr/local/bin/box64"
                )
                packageFile.file.delete()
                RuntimeBundledPackages.installBox64Config(this)
                runOnUiThread {
                    rootFsInfoText.text = "Box64 overlay installed and verified. " +
                        installed.bytesWritten + " expanded bytes; SHA-256 " + installed.sha256
                    statusText.text = "BOX64 FILES INSTALLED. Running Wine self-check will test actual process execution."
                }
            } catch (error: Exception) {
                runOnUiThread {
                    rootFsInfoText.text = "Bundled Box64 install failed: " +
                        (error.message ?: error.javaClass.simpleName)
                }
            }
        }.start()
    }

    private fun downloadAndInstallExternalRuntime(spec: RuntimeExternalPackages.Spec) {
        if (spec.id == "wine-wow64" &&
            !File(filesDir, "runtime/rootfs/usr").isDirectory) {
            rootFsInfoText.text = "Install the Linux ARM64 root filesystem before Wine WOW64."
            return
        }
        rootFsInfoText.text = "Copying and verifying bundled " + spec.id + "…"
        Thread {
            try {
                val downloaded = if (spec.id == "wine-wow64") RuntimeBundledPackages.wine(this) else RuntimeBundledPackages.dxvk(this)
                val result = when (spec.id) {
                    "wine-wow64" -> RuntimeArchiveInstaller.install(
                        downloaded.file,
                        File(filesDir, "runtime/rootfs/opt/wine"),
                        RuntimeArchiveInstaller.Compression.XZ,
                        "bin/wine",
                        stripTopDirectory = true,
                        maxExpandedBytes = 4L * 1024L * 1024L * 1024L
                    )
                    "dxvk" -> RuntimeArchiveInstaller.install(
                        downloaded.file,
                        File(filesDir, "runtime/graphics/dxvk"),
                        RuntimeArchiveInstaller.Compression.GZIP,
                        "x64/d3d9.dll",
                        stripTopDirectory = true
                    )
                    else -> throw IllegalArgumentException("Unknown external runtime package.")
                }
                downloaded.file.delete()
                runOnUiThread {
                    rootFsInfoText.text = spec.filename + " verified and extracted. " +
                        result.bytesWritten + " bytes expanded to " + result.directory.absolutePath
                    statusText.text = spec.id.uppercase() + " VERIFIED AND EXTRACTED; activation still needs testing."
                }
            } catch (error: Exception) {
                runOnUiThread {
                    rootFsInfoText.text = spec.id + " bundled install failed: " +
                        (error.message ?: error.javaClass.simpleName)
                    statusText.text = "RUNTIME PACKAGE INSTALLATION FAILED."
                }
            }
        }.start()
    }

    private fun installCompleteBundledRuntime() {
        if (runtimeInstallInProgress) return
        runtimeInstallInProgress = true
        rootFsInfoText.text = "Installing the complete bundled runtime in dependency order…"
        statusText.text = "INSTALLING BUNDLED LINUX + BOX64 + WINE + DXVK COMPONENTS."
        Thread {
            try {
                val rootArchive = RuntimeBundledPackages.rootfs(this)
                try {
                    RuntimeRootFsInstaller.install(this, rootArchive.file, rootArchive.sha256)
                } finally { rootArchive.file.delete() }
                val patchArchive = RuntimeBundledPackages.rootfsPatches(this)
                try {
                    RuntimeOverlayInstaller.install(this, patchArchive.file, patchArchive.sha256, null)
                } finally { patchArchive.file.delete() }
                runOnUiThread { rootFsInfoText.text = "Linux rootfs and upstream patches installed. Installing Box64…" }

                val boxArchive = RuntimeBundledPackages.box64(this)
                try {
                    RuntimeOverlayInstaller.install(this, boxArchive.file, boxArchive.sha256, "usr/local/bin/box64")
                } finally { boxArchive.file.delete() }
                RuntimeBundledPackages.installBox64Config(this)
                runOnUiThread { rootFsInfoText.text = "Box64 and its default configuration installed. Installing Wine WOW64…" }

                val wineArchive = RuntimeBundledPackages.wine(this)
                try {
                    RuntimeArchiveInstaller.install(
                        wineArchive.file, File(filesDir, "runtime/rootfs/opt/wine"),
                        RuntimeArchiveInstaller.Compression.XZ, "bin/wine",
                        stripTopDirectory = true, maxExpandedBytes = 4L * 1024L * 1024L * 1024L
                    )
                } finally { wineArchive.file.delete() }
                runOnUiThread { rootFsInfoText.text = "Wine WOW64 installed. Installing DXVK…" }

                val dxvkArchive = RuntimeBundledPackages.dxvk(this)
                try {
                    RuntimeArchiveInstaller.install(
                        dxvkArchive.file, File(filesDir, "runtime/graphics/dxvk"),
                        RuntimeArchiveInstaller.Compression.GZIP, "x64/d3d9.dll",
                        stripTopDirectory = true
                    )
                } finally { dxvkArchive.file.delete() }

                runOnUiThread {
                    rootFsInfoText.text = "Runtime archives installed. Creating the dedicated WFC Wine prefix…"
                }
                val prefixResult = WfcPrefixProvisioner.create(this)
                runOnUiThread {
                    rootFsInfoText.text = "Bundled runtime installed. WFC Wine prefix: " + prefixResult.prefix.name +
                        "\\n" + prefixResult.output
                    statusText.text = "WFC PREFIX INITIALISED. PRoot/Box64/Wine execution, Windows display, input, audio and game launch still require verification."
                    runtimeInstallInProgress = false
                }
            } catch (error: Exception) {
                runOnUiThread {
                    rootFsInfoText.text = "Bundled runtime installation stopped: " + (error.message ?: error.javaClass.simpleName)
                    statusText.text = "RUNTIME INSTALLATION INCOMPLETE. Fix the reported error before running Wine."
                    runtimeInstallInProgress = false
                }
            }
        }.start()
    }
    private fun downloadExternalRuntime(spec: RuntimeExternalPackages.Spec) {
        rootFsInfoText.text = "Downloading " + spec.id + "…"
        Thread {
            try {
                val result = RuntimeExternalPackages.download(this, spec)
                runOnUiThread {
                    rootFsInfoText.text = spec.filename + " downloaded and SHA-256 verified (" +
                        result.bytes + " bytes). Stored at " + result.file.absolutePath +
                        ". It is staged only; extraction, PRoot launch wiring and runtime testing are still pending."
                    statusText.text = spec.id.uppercase() + " PACKAGE VERIFIED AND STAGED; NOT YET EXECUTABLE."
                }
            } catch (error: Exception) {
                runOnUiThread {
                    rootFsInfoText.text = spec.id + " download failed: " +
                        (error.message ?: error.javaClass.simpleName)
                    statusText.text = "RUNTIME PACKAGE DOWNLOAD FAILED."
                }
            }
        }.start()
    }

    private fun runWineVersionCheck() {
        rootFsInfoText.text = "Running three timed tests: PRoot Linux guest, native ARM64 Box64, then Wine through Box64…"
        Thread {
            try {
                val result = RuntimeProotLauncher.runWineVersionCheck(this)
                runOnUiThread {
                    rootFsInfoText.text = "Runtime diagnostic result (exit code " + result.exitCode + "):\n" + result.output
                    statusText.text = if (result.exitCode == 0) {
                        "PRoot + BOX64 + WINE SMOKE TESTS PASSED. PE32, graphics and game are still unverified."
                    } else {
                        "RUNTIME CHAIN FAILED AT A DIAGNOSTIC STAGE. Read the exact failure above."
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    rootFsInfoText.text = "PRoot/Wine self-check failed: " +
                        (error.message ?: error.javaClass.simpleName)
                    statusText.text = "LINUX → BOX64 → WINE EXECUTION NOT VERIFIED."
                }
            }
        }.start()
    }

    private fun openRootFsPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, pickRootFsRequest)
    }

    private fun savedRootFsSummary(): String {
        val marker = File(filesDir, "runtime/rootfs/usr")
        return if (marker.isDirectory) {
            "Status: Root filesystem extracted to private runtime storage. Wine/Box64 execution is not enabled yet."
        } else "No Linux root filesystem installed."
    }

    private fun requestRootFsDigest(uri: Uri) {
        val digestInput = EditText(this).apply {
            hint = "64-character SHA-256"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle("Verify Linux root filesystem")
            .setMessage("Enter the SHA-256 published by the trusted package source. The archive will be rejected if it does not match.")
            .setView(digestInput)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Verify and install") { _, _ ->
                val expected = digestInput.text.toString().trim()
                if (!expected.matches(Regex("[0-9a-fA-F]{64}"))) {
                    rootFsInfoText.text = "Install rejected: enter a valid 64-character SHA-256 digest."
                } else {
                    installRootFsArchive(uri, expected)
                }
            }
            .show()
    }

    private fun installRootFsArchive(uri: Uri, expectedSha256: String) {
        rootFsInfoText.text = "Copying and verifying root filesystem archive…"
        Thread {
            val staged = File(cacheDir, "rootfs-import.tar.zst")
            try {
                contentResolver.openInputStream(uri)?.use { input ->
                    staged.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 4L * 1024L * 1024L * 1024L) {
                                "Compressed root filesystem archive exceeds 4 GiB safety limit."
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                } ?: throw IllegalStateException("Android could not open the selected archive.")
                val result = RuntimeRootFsInstaller.install(this, staged, expectedSha256)
                runOnUiThread {
                    rootFsInfoText.text = "Installed: " + result.directory.name +
                        "\nSHA-256: " + result.sha256 +
                        "\nExpanded: " + result.bytesWritten + " bytes\n" + savedRootFsSummary()
                    statusText.text = "LINUX ROOT FILESYSTEM INSTALLED AND HASH-VERIFIED. Wine and Box64 are still separate missing components."
                }
            } catch (error: Exception) {
                runOnUiThread {
                    rootFsInfoText.text = "Root filesystem install failed: " +
                        (error.message ?: error.javaClass.simpleName)
                }
            } finally {
                staged.delete()
            }
        }.start()
    }

    private fun openPhysxPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, pickPhysxRequest)
    }

    private fun openWfcSetupPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, pickWfcSetupRequest)
    }

    private fun savedWfcSetupSummary(): String {
        val name = prefs.getString("wfc_setup_name", null)
        val hash = prefs.getString("wfc_setup_sha256", null)
        val file = File(filesDir, "third_party_installers/wfc_setup.exe")
        return if (name != null && hash != null && file.isFile) {
            "Imported: $name\\nSHA-256: $hash\\nSize: ${file.length()} bytes\\nStatus: Stored locally; Windows execution is not available in this build."
        } else "No WFC setup launcher imported."
    }

    private fun importWfcSetup(uri: Uri) {
        val displayName = queryDisplayName(uri) ?: "setup.exe"
        if (!displayName.endsWith(".exe", ignoreCase = true)) {
            wfcSetupInfoText.text = "Import rejected: choose the WFC Windows setup .exe."
            return
        }
        val peType = inspectPe(uri)
        if (peType != "32-bit x86 Windows executable" && peType != "64-bit x86-64 Windows executable") {
            wfcSetupInfoText.text = "Import rejected: expected a Windows x86/x64 PE installer; detected: $peType"
            return
        }
        val directory = File(filesDir, "third_party_installers")
        if (!directory.exists() && !directory.mkdirs()) {
            wfcSetupInfoText.text = "Import failed: cannot create private installer storage."
            return
        }
        val temporary = File(directory, "wfc_setup.exe.tmp")
        val destination = File(directory, "wfc_setup.exe")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            contentResolver.openInputStream(uri)?.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > 1024L * 1024L * 1024L) throw IllegalStateException("Setup launcher exceeds 1 GiB safety limit.")
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            } ?: throw IllegalStateException("Android could not open the selected file.")
            if (total < 1024L) throw IllegalStateException("Selected setup launcher is unexpectedly small.")
            if (destination.exists() && !destination.delete()) throw IllegalStateException("Could not replace previous WFC setup launcher.")
            if (!temporary.renameTo(destination)) throw IllegalStateException("Could not finalize WFC setup copy.")
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            prefs.edit().putString("wfc_setup_name", displayName)
                .putString("wfc_setup_sha256", hash).apply()
            wfcSetupInfoText.text = savedWfcSetupSummary() + "\\nPE type: $peType"
            statusText.text = "WFC SETUP LAUNCHER IMPORTED. Stored locally; it cannot run until Wine and the required x86/x64 guest runtime are integrated."
        } catch (e: Exception) {
            temporary.delete()
            wfcSetupInfoText.text = "Import failed: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun savedPhysxSummary(): String {
        val name = prefs.getString("physx_installer_name", null)
        val hash = prefs.getString("physx_installer_sha256", null)
        val file = File(filesDir, "third_party_installers/physx_setup.exe")
        return if (name != null && hash != null && file.isFile) {
            "Imported: $name\nSHA-256: $hash\nSize: ${file.length()} bytes\nStatus: Stored locally; execution awaits Wine + x86 guest support."
        } else "No PhysX installer imported. Original game files remain untouched."
    }

    private fun importPhysxInstaller(uri: Uri) {
        // Some Android document providers omit or rewrite filename extensions.
        // Identify the selected file by its PE header, not by its display-name suffix.
        val displayName = queryDisplayName(uri)?.takeIf { it.isNotBlank() } ?: "physx_setup.exe"
        val peType = inspectPe(uri)
        if (peType != "32-bit x86 Windows executable") {
            physxInfoText.text = "Import rejected: selected file is not a 32-bit x86 Windows PE installer. Detected: $peType"
            return
        }
        val directory = File(filesDir, "third_party_installers")
        if (!directory.exists() && !directory.mkdirs()) {
            physxInfoText.text = "Import failed: cannot create private installer storage."
            return
        }
        val temporary = File(directory, "physx_setup.exe.tmp")
        val destination = File(directory, "physx_setup.exe")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            contentResolver.openInputStream(uri)?.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > 512L * 1024L * 1024L) throw IllegalStateException("Installer exceeds 512 MiB safety limit.")
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            } ?: throw IllegalStateException("Android could not open the selected file.")
            if (total < 1024L) throw IllegalStateException("Selected installer is unexpectedly small.")
            if (destination.exists() && !destination.delete()) throw IllegalStateException("Could not replace previous staged installer.")
            if (!temporary.renameTo(destination)) throw IllegalStateException("Could not finalize installer copy.")
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            prefs.edit().putString("physx_installer_name", displayName)
                .putString("physx_installer_sha256", hash).apply()
            physxInfoText.text = savedPhysxSummary() + "\nPE type: $peType"
            statusText.text = "PHYSX INSTALLER IMPORTED. It is stored privately but cannot run until Wine and 32-bit x86 execution are integrated."
        } catch (e: Exception) {
            temporary.delete()
            physxInfoText.text = "Import failed: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return null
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
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if (requestCode == pickPhysxRequest) {
            importPhysxInstaller(uri)
            return
        }
        if (requestCode == pickWfcSetupRequest) {
            importWfcSetup(uri)
            return
        }
        if (requestCode == pickRootFsRequest) {
            requestRootFsDigest(uri)
            return
        }
        if (requestCode != pickFolderRequest) return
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
