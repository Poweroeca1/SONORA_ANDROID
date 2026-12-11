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

/** Android client for SONORA's asynchronous ACE-Step full-song job API. */
public final class MusicJobApiClient {
    public interface Callback {
        void onProgress(String message);
        void onSuccess(byte[] wavAudio);
        void onError(String message);
    }

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 180000;
    private static final int MAX_POLLS = 180;
    private static final long POLL_INTERVAL_MS = 5000L;

    private final String baseUrl;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    public MusicJobApiClient(String baseUrl) {
        if (baseUrl == null || !baseUrl.trim().startsWith("https://")) {
            throw new IllegalArgumentException("Érvényes HTTPS backend-cím szükséges.");
        }
        this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
    }

    public void generate(String prompt, String lyrics, int durationSeconds,
                         String vocalLanguage, int bpm, boolean instrumental,
                         Callback callback) {
        if (prompt == null || prompt.trim().length() < 3) {
            callback.onError("Adj meg legalább 3 karakteres zenei leírást.");
            return;
        }
        if (durationSeconds < 10 || durationSeconds > 300) {
            callback.onError("A teljes dal hossza 10 másodperc és 5 perc között lehet.");
            return;
        }

        executor.execute(() -> {
            try {
                postProgress(callback, "Kapcsolódás a SONORA zenei motorhoz…");
                JSONObject request = new JSONObject();
                request.put("prompt", prompt.trim());
                request.put("lyrics", lyrics == null ? "" : lyrics);
                request.put("duration_seconds", durationSeconds);
                request.put("vocal_language", vocalLanguage == null ? "hu" : vocalLanguage);
                request.put("instrumental", instrumental);
                if (bpm >= 30 && bpm <= 300) request.put("bpm", bpm);

                JSONObject accepted = requestJson("POST", "/api/music/jobs", request);
                String jobId = accepted.optString("job_id", "");
                if (jobId.isEmpty()) throw new IllegalStateException("A szerver nem adott vissza feladatazonosítót.");

                for (int attempt = 0; attempt < MAX_POLLS; attempt++) {
                    JSONObject state = requestJson("GET", "/api/music/jobs/" + jobId, null);
                    String status = state.optString("status", "unknown");
                    if ("succeeded".equals(status)) {
                        String audioUrl = state.optString("audio_url", "");
                        if (!audioUrl.startsWith("/api/music/jobs/") || !audioUrl.endsWith("/audio")) {
                            throw new IllegalStateException("A szerver érvénytelen hangfájl-hivatkozást küldött.");
                        }
                        postProgress(callback, "A dal elkészült, hangfájl letöltése…");
                        byte[] audio = requestBytes(audioUrl);
                        if (audio.length < 44 || audio[0] != 'R' || audio[1] != 'I'
                                || audio[2] != 'F' || audio[3] != 'F') {
                            throw new IllegalStateException("A szerver nem érvényes WAV-fájlt küldött.");
                        }
                        main.post(() -> callback.onSuccess(audio));
                        return;
                    }
                    if ("failed".equals(status)) {
                        throw new IllegalStateException(state.optString("error", "A zenegenerálás sikertelen."));
                    }
                    postProgress(callback, "Zene készül… (" + (attempt + 1) + ")");
                    Thread.sleep(POLL_INTERVAL_MS);
                }
                throw new IllegalStateException("A generálás túllépte a várakozási időt. Próbáld újra később.");
            } catch (Exception e) {
                String message = e.getMessage() == null ? "Ismeretlen hálózati hiba" : e.getMessage();
                main.post(() -> callback.onError(message));
            }
        });
    }

    private JSONObject requestJson(String method, String path, JSONObject body) throws Exception {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestProperty("Accept", "application/json");
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String response = stream == null ? "" : readText(stream);
            if (status < 200 || status >= 300) throw new IllegalStateException("HTTP " + status + ": " + response);
            return new JSONObject(response);
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private byte[] requestBytes(String path) throws Exception {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestProperty("Accept", "audio/wav");
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                InputStream error = connection.getErrorStream();
                throw new IllegalStateException("Hangfájl-letöltési hiba: HTTP " + status
                        + (error == null ? "" : " — " + readText(error)));
            }
            try (InputStream in = connection.getInputStream();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                return out.toByteArray();
            }
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String readText(InputStream input) throws Exception {
        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void postProgress(Callback callback, String message) {
        main.post(() -> callback.onProgress(message));
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
