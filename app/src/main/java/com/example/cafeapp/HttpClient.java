package com.example.cafeapp;

import android.os.Handler;
import android.os.Looper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small REST client built on HttpURLConnection. */
public final class HttpClient {
    private static final int TIMEOUT_MS = 15000;
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);

    private HttpClient() { }

    public interface Callback {
        void onSuccess(String body);
        void onError(String message);
    }

    /** GET request in the background. The callback runs on the main thread. */
    public static void getAsync(String url, Callback callback) {
        Handler main = new Handler(Looper.getMainLooper());
        EXECUTOR.execute(() -> {
            try {
                String body = request("GET", url, null);
                main.post(() -> callback.onSuccess(body));
            } catch (IOException e) {
                main.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /** Sends a request and returns the response body. Must not run on the main thread. */
    public static String request(String method, String url, String jsonBody) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("Accept", "application/json");
            if ("PATCH".equals(method)) {
                // PATCH is sent as POST with an override header, which Firebase accepts
                connection.setRequestMethod("POST");
                connection.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            } else {
                connection.setRequestMethod(method);
            }
            if (jsonBody != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                }
            }
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("Server returned HTTP " + code);
            }
            try (InputStream in = connection.getInputStream()) {
                return readAll(in);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = in.read(buffer)) != -1) {
            out.write(buffer, 0, count);
        }
        return out.toString("UTF-8");
    }
}
