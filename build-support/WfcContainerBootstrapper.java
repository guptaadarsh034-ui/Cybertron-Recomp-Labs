package com.winlator;

import android.os.SystemClock;

import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.box64.Box64Preset;
import com.winlator.core.AppUtils;
import com.winlator.core.GPUHelper;
import com.winlator.xenvironment.RootFS;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Provisions one WFC container without doing filesystem scans or container
 * enumeration on the Android main thread.
 */
public final class WfcContainerBootstrapper {
    private static final String MARKER = "cybertronWfcOnly";
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static final ExecutorService BOOTSTRAP_EXECUTOR =
            Executors.newSingleThreadExecutor(r -> new Thread(r, "Cybertron-WFC-Bootstrap"));
    private static volatile boolean WAITING_FOR_ROOTFS = false;
    private static long setupStartedAt;

    private WfcContainerBootstrapper() {}

    public static void ensure(MainActivity activity) {
        if (activity == null || !STARTED.compareAndSet(false, true)) return;
        setupStartedAt = SystemClock.elapsedRealtime();
        CrashLogger.event(activity, "WFC bootstrap requested");
        if (activity.isFinishing()) {
            STARTED.set(false);
            return;
        }

        // RootFS validation can touch a large directory tree. Keep it off the UI thread.
        BOOTSTRAP_EXECUTOR.execute(() -> {
            if (activity.isFinishing()) {
                STARTED.set(false);
                return;
            }
            try {
                if (RootFS.find(activity).isValid()) {
                    createIfMissing(activity, null);
                }
                else {
                    WAITING_FOR_ROOTFS = true;
                    CrashLogger.event(activity, "WFC bootstrap waiting for RootFS installer completion callback");
                }
            }
            catch (Throwable error) {
                CrashLogger.record(activity, "WFC RootFS validation failed", error);
                STARTED.set(false);
            }
        });
    }

    /** Called directly by RootFSInstaller after a successful extraction. */
    public static void onRootFSReady(MainActivity activity, Runnable onComplete) {
        if (activity == null || activity.isFinishing()) {
            WAITING_FOR_ROOTFS = false;
            STARTED.set(false);
            if (onComplete != null) onComplete.run();
            return;
        }
        WAITING_FOR_ROOTFS = false;
        BOOTSTRAP_EXECUTOR.execute(() -> {
            if (!STARTED.get()) {
                ensure(activity);
                if (onComplete != null) activity.runOnUiThread(onComplete);
                return;
            }
            CrashLogger.event(activity, "RootFS ready callback received; provisioning WFC container");
            createIfMissing(activity, onComplete);
        });
    }

    /** Releases the startup guard if RootFS extraction fails. */
    public static void onRootFSInstallFailed(MainActivity activity) {
        WAITING_FOR_ROOTFS = false;
        STARTED.set(false);
        if (activity != null) CrashLogger.event(activity, "WFC bootstrap released after RootFS installation failure");
    }

    private static void showToast(MainActivity activity, String message) {
        activity.runOnUiThread(() -> {
            if (!activity.isFinishing()) AppUtils.showToast(activity, message);
        });
    }

    private static void createIfMissing(MainActivity activity, Runnable onComplete) {
        if (activity.isFinishing()) {
            STARTED.set(false);
            if (onComplete != null) onComplete.run();
            return;
        }
        long phaseStartedAt = SystemClock.elapsedRealtime();
        CrashLogger.event(activity, "WFC RootFS ready; checking container template");
        try {
            ContainerManager manager = new ContainerManager(activity);
            short adrenoModel = GPUHelper.getAdrenoModelId(activity);
            String screenSize = adrenoModel >= 800 ? "1280x720" :
                    adrenoModel >= 700 ? "960x540" :
                    adrenoModel >= 600 ? "960x540" : "800x450";
            String graphicsDriver = com.winlator.container.GraphicsDrivers.getDefaultDriver(activity);
            String profileName = adrenoModel >= 800 ? "snapdragon-8-high" :
                    adrenoModel >= 700 ? "snapdragon-7-balanced" :
                    adrenoModel >= 600 ? "snapdragon-6-compatibility" :
                    "generic-vulkan-safe";

            for (Container existing : manager.getContainers()) {
                if ("1".equals(existing.getExtra(MARKER))) {
                    // Avoid rewriting the container on every launch. Only persist when
                    // the stored profile differs from the selected device profile.
                    boolean changed = !screenSize.equals(existing.getScreenSize()) ||
                            !graphicsDriver.equals(existing.getGraphicsDriver()) ||
                            !profileName.equals(existing.getExtra("cybertronProfile"));
                    if (changed) {
                        existing.setScreenSize(screenSize);
                        existing.setGraphicsDriver(graphicsDriver);
                        existing.setDXWrapper(Container.DEFAULT_DXWRAPPER);
                        existing.setEnvVars(Container.DEFAULT_ENV_VARS);
                        existing.setBox64Preset(Box64Preset.INTERMEDIATE);
                        existing.putExtra("cybertronGpuModel", String.valueOf(adrenoModel));
                        existing.putExtra("cybertronResolution", screenSize);
                        existing.putExtra("cybertronGraphicsDriver", graphicsDriver);
                        existing.putExtra("cybertronProfile", profileName);
                        existing.saveData();
                    }
                    manager.activateContainer(existing);
                    CrashLogger.event(activity, "Existing WFC container reused; scan/profile phase " +
                            (SystemClock.elapsedRealtime() - phaseStartedAt) + " ms; total " +
                            (SystemClock.elapsedRealtime() - setupStartedAt) + " ms");
                    STARTED.set(false);
                    if (onComplete != null) onComplete.run();
                    return;
                }
            }

            JSONObject data = new JSONObject();
            data.put("name", "Cybertron WFC");
            data.put("screenSize", screenSize);
            data.put("envVars", Container.DEFAULT_ENV_VARS);
            data.put("graphicsDriver", graphicsDriver);
            data.put("dxwrapper", Container.DEFAULT_DXWRAPPER);
            data.put("wincomponents", Container.DEFAULT_WINCOMPONENTS);
            data.put("audioDriver", Container.DEFAULT_AUDIO_DRIVER);
            data.put("box64Preset", Box64Preset.INTERMEDIATE);
            data.put("startupSelection", Container.STARTUP_SELECTION_ESSENTIAL);
            JSONObject profile = new JSONObject();
            profile.put(MARKER, "1");
            profile.put("cybertronGpuModel", String.valueOf(adrenoModel));
            profile.put("cybertronProfile", profileName);
            profile.put("cybertronResolution", screenSize);
            profile.put("cybertronGraphicsDriver", graphicsDriver);
            data.put("extraData", profile);
            CrashLogger.event(activity, "WFC container prefix extraction started; profile=" + profileName);
            manager.createContainerAsync(data, container -> {
                if (container == null) {
                    CrashLogger.event(activity, "WFC container prefix extraction failed");
                    STARTED.set(false);
                    showToast(activity, "Cybertron WFC container creation failed.");
                    if (onComplete != null) onComplete.run();
                    return;
                }
                container.putExtra(MARKER, "1");
                container.saveData();
                manager.activateContainer(container);
                CrashLogger.event(activity, "WFC container prefix ready in " +
                        (SystemClock.elapsedRealtime() - setupStartedAt) + " ms");
                STARTED.set(false);
                showToast(activity, "Cybertron WFC container is ready.");
                if (onComplete != null) activity.runOnUiThread(onComplete);
            });
        }
        catch (JSONException e) {
            CrashLogger.record(activity, "WFC container configuration failed", e);
            STARTED.set(false);
            showToast(activity, "Cybertron WFC container configuration failed.");
            if (onComplete != null) onComplete.run();
        }
        catch (Throwable error) {
            CrashLogger.record(activity, "WFC container bootstrap failed", error);
            STARTED.set(false);
            showToast(activity, "Cybertron WFC startup failed. Check diagnostics.");
            if (onComplete != null) onComplete.run();
        }
    }
}
