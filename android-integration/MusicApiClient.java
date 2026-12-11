package com.sonora.studio;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Minimal Android client for the SONORA AI Studio Music Engine.
 *
 * Configure baseUrl with a deployed HTTPS backend, e.g. https://api.example.com.
 * Never embed private provider/API keys in the APK.
 */
public final class MusicApiClient {
    public interface Callback {
        void onSuccess(byte[] wavAudio);
        void onError(String message);
    }

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 180000;
    private final String baseUrl;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public MusicApiClient(String baseUrl) {
        if (baseUrl == null || !baseUrl.startsWith("https://")) {
            throw new IllegalArgumentException("A valid HTTPS Music Engine URL is required");
        }
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public void generate(String prompt, int durationSeconds, String genre,
                         String mood, boolean instrumental, Callback callback) {
        if (prompt == null || prompt.trim().length() < 3) {
            callback.onError("Adj meg legalább 3 karakteres zenei leírást.");
            return;
        }
        if (durationSeconds < 1 || durationSeconds > 30) {
            callback.onError("A jelenlegi prototípus 1–30 másodpercet támogat.");
            return;
        }

        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(baseUrl + "/api/music/generate");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Accept", "audio/wav");

                JSONObject body = new JSONObject();
                body.put("prompt", prompt.trim());
                body.put("duration_seconds", durationSeconds);
                body.put("genre", genre == null ? "pop" : genre);
                body.put("mood", mood == null ? "energetic" : mood);
                body.put("instrumental", instrumental);

                byte[] request = body.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(request);
                }

                int status = connection.getResponseCode();
                if (status < 200 || status >= 300) {
                    InputStream error = connection.getErrorStream();
                    String detail = error == null ? "HTTP " + status : readText(error);
                    throw new IllegalStateException(detail);
                }

                byte[] audio;
                try (InputStream in = connection.getInputStream();
                     ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                    audio = out.toByteArray();
                }
                if (audio.length < 44 || audio[0] != 'R' || audio[1] != 'I'
                        || audio[2] != 'F' || audio[3] != 'F') {
                    throw new IllegalStateException("A szerver nem érvényes WAV-fájlt küldött.");
                }
                main.post(() -> callback.onSuccess(audio));
            } catch (Exception e) {
                String message = e.getMessage() == null ? "Ismeretlen hálózati hiba" : e.getMessage();
                main.post(() -> callback.onError(message));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static String readText(InputStream input) throws Exception {
        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[2048];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    public void shutdown() {
        executor.shutdown();
    }
}
