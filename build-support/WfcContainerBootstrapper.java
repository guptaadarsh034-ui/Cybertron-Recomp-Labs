package com.winlator;

import android.os.Handler;
import android.os.Looper;

import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.core.AppUtils;
import com.winlator.xenvironment.RootFS;

import org.json.JSONException;
import org.json.JSONObject;

/** Creates and activates the single managed WFC container after RootFS is ready. */
public final class WfcContainerBootstrapper {
    private static final String MARKER = "cybertronWfcOnly";
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private WfcContainerBootstrapper() {}

    public static void ensure(MainActivity activity) {
        waitForRootFS(activity, 0);
    }

    private static void waitForRootFS(MainActivity activity, int attempt) {
        if (activity.isFinishing()) return;
        if (RootFS.find(activity).isValid()) {
            createIfMissing(activity);
            return;
        }
        if (attempt < 120) {
            HANDLER.postDelayed(() -> waitForRootFS(activity, attempt + 1), 1500);
        }
        else {
            AppUtils.showToast(activity, "Cybertron setup: system files are not ready. Reopen the app after installation.");
        }
    }

    private static void createIfMissing(MainActivity activity) {
        ContainerManager manager = new ContainerManager(activity);
        for (Container existing : manager.getContainers()) {
            if ("1".equals(existing.getExtra(MARKER))) {
                manager.activateContainer(existing);
                return;
            }
        }
        try {
            JSONObject data = new JSONObject();
            data.put("name", "Cybertron WFC");
            data.put("screenSize", "1280x720");
            data.put("envVars", Container.DEFAULT_ENV_VARS);
            data.put("graphicsDriver", com.winlator.container.GraphicsDrivers.DEFAULT_VULKAN_DRIVER + "," +
                    com.winlator.container.GraphicsDrivers.DEFAULT_OPENGL_DRIVER);
            data.put("dxwrapper", Container.DEFAULT_DXWRAPPER);
            data.put("wincomponents", Container.DEFAULT_WINCOMPONENTS);
            data.put("audioDriver", Container.DEFAULT_AUDIO_DRIVER);
            data.put("startupSelection", Container.STARTUP_SELECTION_ESSENTIAL);
            data.put("extraData", new JSONObject().put(MARKER, "1"));
            manager.createContainerAsync(data, container -> {
                if (container == null) {
                    AppUtils.showToast(activity, "Cybertron WFC container creation failed.");
                    return;
                }
                container.putExtra(MARKER, "1");
                container.saveData();
                manager.activateContainer(container);
                AppUtils.showToast(activity, "Cybertron WFC container is ready.");
            });
        }
        catch (JSONException e) {
            AppUtils.showToast(activity, "Cybertron WFC container configuration failed.");
        }
    }
}
