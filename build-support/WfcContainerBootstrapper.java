package com.winlator;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.box64.Box64Preset;
import com.winlator.core.AppUtils;
import com.winlator.core.GPUHelper;
import com.winlator.xenvironment.RootFS;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.concurrent.atomic.AtomicBoolean;

/** Creates and activates the single managed WFC container after RootFS is ready. */
public final class WfcContainerBootstrapper {
    private static final String MARKER = "cybertronWfcOnly";
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static long setupStartedAt;

    private WfcContainerBootstrapper() {}

    public static void ensure(MainActivity activity) {
        if (!STARTED.compareAndSet(false, true)) return;
        setupStartedAt = SystemClock.elapsedRealtime();
        CrashLogger.event(activity, "WFC bootstrap requested");
        waitForRootFS(activity, 0);
    }

    private static void waitForRootFS(MainActivity activity, int attempt) {
        if (activity.isFinishing()) {
            STARTED.set(false);
            CrashLogger.event(activity, "WFC bootstrap cancelled because the activity is finishing");
            return;
        }
        if (RootFS.find(activity).isValid()) {
            createIfMissing(activity);
            return;
        }
        if (attempt < 400) {
            if (attempt > 0 && attempt % 20 == 0) {
                CrashLogger.event(activity, "Still waiting for RootFS after " +
                        ((SystemClock.elapsedRealtime() - setupStartedAt) / 1000) +
                        " seconds; poll=" + attempt);
            }
            HANDLER.postDelayed(() -> waitForRootFS(activity, attempt + 1), 1500);
        }
        else {
            STARTED.set(false);
            CrashLogger.event(activity, "WFC bootstrap stopped waiting for RootFS after 10 minutes");
            AppUtils.showToast(activity, "Cybertron setup: system files are not ready. Reopen the app after installation.");
        }
    }

    private static void createIfMissing(MainActivity activity) {
        CrashLogger.event(activity, "WFC RootFS ready; checking container template");
        ContainerManager manager = new ContainerManager(activity);
        short adrenoModel = GPUHelper.getAdrenoModelId(activity);
        // Conservative defaults: 6xx starts at 540p; 7xx/8xx starts at 720p.
        // Turnip is selected only when an Adreno model is positively identified.
        String screenSize = "960x540";
        String graphicsDriver = com.winlator.container.GraphicsDrivers.getDefaultDriver(activity);
        for (Container existing : manager.getContainers()) {
            if ("1".equals(existing.getExtra(MARKER))) {
                existing.setScreenSize(screenSize);
                existing.setGraphicsDriver(graphicsDriver);
                existing.setDXWrapper(Container.DEFAULT_DXWRAPPER);
                existing.setEnvVars(Container.DEFAULT_ENV_VARS);
                existing.setBox64Preset(Box64Preset.INTERMEDIATE);
                existing.putExtra("cybertronGpuModel", String.valueOf(adrenoModel));
                existing.putExtra("cybertronResolution", screenSize);
                existing.putExtra("cybertronGraphicsDriver", graphicsDriver);
                existing.putExtra("cybertronProfile", adrenoModel >= 800 ? "snapdragon-8-high" :
                        adrenoModel >= 700 ? "snapdragon-7-balanced" :
                        adrenoModel >= 600 ? "snapdragon-6-compatibility" : "generic-vulkan-safe");
                existing.saveData();
                manager.activateContainer(existing);
                CrashLogger.event(activity, "Existing WFC container reused in " + (SystemClock.elapsedRealtime() - setupStartedAt) + " ms");
                STARTED.set(false);
                return;
            }
        }
        try {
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
            profile.put("cybertronProfile", adrenoModel >= 800 ? "snapdragon-8-high" :
                    adrenoModel >= 700 ? "snapdragon-7-balanced" :
                    adrenoModel >= 600 ? "snapdragon-6-compatibility" : "generic-vulkan-safe");
            profile.put("cybertronResolution", screenSize);
            profile.put("cybertronGraphicsDriver", graphicsDriver);
            data.put("extraData", profile);
            CrashLogger.event(activity, "WFC container prefix extraction started");
            manager.createContainerAsync(data, container -> {
                if (container == null) {
                    CrashLogger.event(activity, "WFC container prefix extraction failed");
                    STARTED.set(false);
                    AppUtils.showToast(activity, "Cybertron WFC container creation failed.");
                    return;
                }
                container.putExtra(MARKER, "1");
                container.saveData();
                manager.activateContainer(container);
                CrashLogger.event(activity, "WFC container prefix ready in " + (SystemClock.elapsedRealtime() - setupStartedAt) + " ms");
                STARTED.set(false);
                AppUtils.showToast(activity, "Cybertron WFC container is ready.");
            });
        }
        catch (JSONException e) {
            CrashLogger.record(activity, "WFC container configuration failed", e);
            STARTED.set(false);
            AppUtils.showToast(activity, "Cybertron WFC container configuration failed.");
        }
    }
}
