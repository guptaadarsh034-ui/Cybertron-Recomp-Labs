package com.winlator;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Persists uncaught Java crashes and startup breadcrumbs for field diagnosis. */
public final class CrashLogger {
    private static final String TAG = "CybertronDiagnostics";
    private static Context appContext;
    private static Thread.UncaughtExceptionHandler previous;

    private CrashLogger() {}

    public static synchronized void install(Context context) {
        if (previous != null) return;
        appContext = context.getApplicationContext();
        previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            record(appContext, "uncaught exception on " + thread.getName(), error);
            if (previous != null) previous.uncaughtException(thread, error);
        });
        event(appContext, "crash logger installed");
    }

    public static void event(Context context, String message) {
        append(context, "\n[" + timestamp() + "] " + message + "\n");
    }

    public static void record(Context context, String stage, Throwable error) {
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        append(context, "\n[" + timestamp() + "] FAILURE: " + stage + "\n" + trace + "\n");
        Log.e(TAG, stage, error);
    }

    private static String timestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
    }

    private static synchronized void append(Context context, String value) {
        if (context == null) return;
        try {
            File file = new File(context.getFilesDir(), "cybertron-diagnostics.log");
            try (FileOutputStream output = new FileOutputStream(file, true)) {
                output.write(value.getBytes(StandardCharsets.UTF_8));
                output.flush();
                output.getFD().sync();
            }
        }
        catch (Exception error) {
            Log.e(TAG, "Unable to persist diagnostics", error);
        }
    }
}
