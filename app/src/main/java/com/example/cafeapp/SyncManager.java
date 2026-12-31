package com.example.cafeapp;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Runs CloudSync in the background, one sync at a time. */
public final class SyncManager {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private SyncManager() { }

    public interface Listener {
        /** error is null when the sync worked. Runs on the main thread. */
        void onFinished(CloudSync.Result result, String error);
    }

    /** Does nothing until a cloud URL is saved. The listener may be null. */
    public static void start(Context context, Listener listener) {
        Context app = context.getApplicationContext();
        String url = AppSettings.get(app, AppSettings.CLOUD_URL);
        if (url.isEmpty()) return;

        Handler main = new Handler(Looper.getMainLooper());
        EXECUTOR.execute(() -> {
            CloudSync.Result result = null;
            String error = null;
            try {
                result = CloudSync.run(CafeDbHelper.get(app), url);
                AppSettings.put(app, AppSettings.LAST_SYNC,
                        new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                .format(new Date()));
                if (result.downloaded > 0) {
                    app.getContentResolver().notifyChange(CafeProvider.MENU_URI, null);
                }
            } catch (Exception e) { // no internet, wrong URL or unexpected data
                error = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            if (listener != null) {
                CloudSync.Result finalResult = result;
                String finalError = error;
                main.post(() -> listener.onFinished(finalResult, finalError));
            }
        });
    }
}
