package com.aksessetara.api;

import com.aksessetara.config.SupabaseConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Reusable HTTPS REST client for Supabase Auth (/auth/v1) and PostgREST (/rest/v1)
 * with optional single-retry JWT auto-refresh on 401 Unauthorized.
 */
public class SupabaseHttpClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final SupabaseConfig config;
    private final HttpClient httpClient;
    private volatile Supplier<Optional<String>> tokenRefresher;

    public SupabaseHttpClient(SupabaseConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .build();
    }

    public void setTokenRefresher(Supplier<Optional<String>> tokenRefresher) {
        this.tokenRefresher = tokenRefresher;
    }

    public String get(String path, String bearerToken) {
        return send("GET", path, null, bearerToken, null);
    }

    public String post(String path, String jsonBody, String bearerToken, String preferHeader) {
        return send("POST", path, jsonBody, bearerToken, preferHeader);
    }

    public String patch(String path, String jsonBody, String bearerToken, String preferHeader) {
        return send("PATCH", path, jsonBody, bearerToken, preferHeader);
    }

    public String delete(String path, String bearerToken) {
        return send("DELETE", path, null, bearerToken, null);
    }

    private String send(String method, String path, String jsonBody, String bearerToken, String preferHeader) {
        return sendInternal(method, path, jsonBody, bearerToken, preferHeader, true);
    }

    private String sendInternal(String method, String path, String jsonBody,
                                String bearerToken, String preferHeader, boolean allowRefreshRetry) {
        if (!config.isConfigured()) {
            throw new ApiException("Supabase belum dikonfigurasi pada .env", 0);
        }
        String url = config.getSupabaseUrl() + path;
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .header("apikey", config.getSupabaseAnonKey())
                .header("Content-Type", "application/json");

        String token = resolveBearerToken(bearerToken, config.getSupabaseAnonKey());
        builder.header("Authorization", "Bearer " + token);

        if (preferHeader != null && !preferHeader.isBlank()) {
            builder.header("Prefer", preferHeader);
        }

        HttpRequest.BodyPublisher bodyPublisher = jsonBody != null
                ? HttpRequest.BodyPublishers.ofString(jsonBody)
                : HttpRequest.BodyPublishers.noBody();

        HttpRequest request = builder.method(method, bodyPublisher).build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return response.body();
            }
            if (response.statusCode() == 401
                    && allowRefreshRetry
                    && shouldAttemptTokenRefresh(path, bearerToken, config.getSupabaseAnonKey())) {
                Supplier<Optional<String>> refresher = this.tokenRefresher;
                if (refresher != null) {
                    Optional<String> refreshedToken = refresher.get();
                    if (refreshedToken.isPresent()
                            && !refreshedToken.get().isBlank()
                            && !refreshedToken.get().equals(token)) {
                        return sendInternal(method, path, jsonBody, refreshedToken.get(), preferHeader, false);
                    }
                }
            }
            String detail = extractSafeErrorMessage(response.body());
            String message = detail.isEmpty()
                    ? "Permintaan ke server Supabase gagal (kode " + response.statusCode() + ")"
                    : detail + " (kode " + response.statusCode() + ")";
            throw new ApiException(message, response.statusCode());
        } catch (IOException e) {
            throw new ApiException("Koneksi ke server Supabase gagal.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Permintaan jaringan dibatalkan.", e);
        }
    }

    public static boolean shouldAttemptTokenRefresh(String path, String bearerToken, String anonKey) {
        if (path == null || path.startsWith("/auth/v1/")) {
            return false;
        }
        if (bearerToken == null || bearerToken.isBlank() || !isLikelyJwt(bearerToken)) {
            return false;
        }
        return anonKey == null || !bearerToken.trim().equals(anonKey.trim());
    }

    public static String resolveBearerToken(String bearerToken, String anonKey) {
        if (bearerToken != null && !bearerToken.isBlank() && isLikelyJwt(bearerToken)) {
            return bearerToken.trim();
        }
        return anonKey != null ? anonKey : "";
    }

    private static boolean isLikelyJwt(String token) {
        String trimmed = token.trim();
        if (trimmed.startsWith("sim-")) {
            return false;
        }
        int firstDot = trimmed.indexOf('.');
        int lastDot = trimmed.lastIndexOf('.');
        return firstDot > 0 && lastDot > firstDot && lastDot < trimmed.length() - 1;
    }

    private static String extractSafeErrorMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }
        try {
            JsonElement parsed = JsonParser.parseString(responseBody);
            if (!parsed.isJsonObject()) {
                return "";
            }
            JsonObject obj = parsed.getAsJsonObject();
            for (String key : new String[]{"msg", "error_description", "message", "hint"}) {
                if (obj.has(key) && !obj.get(key).isJsonNull()) {
                    String value = obj.get(key).getAsString().trim();
                    if (!value.isEmpty() && value.length() <= 180) {
                        return value;
                    }
                }
            }
        } catch (RuntimeException ignored) {
            return "";
        }
        return "";
    }
}
