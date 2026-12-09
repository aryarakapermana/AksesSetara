package com.aksessetara.api;

import com.aksessetara.config.SupabaseConfig;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Reusable HTTPS REST client for Supabase Auth (/auth/v1) and PostgREST (/rest/v1).
 */
public class SupabaseHttpClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final SupabaseConfig config;
    private final HttpClient httpClient;

    public SupabaseHttpClient(SupabaseConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .build();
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
        if (!config.isConfigured()) {
            throw new ApiException("Supabase belum dikonfigurasi pada .env", 0);
        }
        String url = config.getSupabaseUrl() + path;
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .header("apikey", config.getSupabaseAnonKey())
                .header("Content-Type", "application/json");

        String token = (bearerToken != null && !bearerToken.isBlank())
                ? bearerToken
                : config.getSupabaseAnonKey();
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
            throw new ApiException("Supabase API error (" + response.statusCode() + ")", response.statusCode());
        } catch (IOException e) {
            throw new ApiException("Koneksi ke server Supabase gagal.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Permintaan jaringan dibatalkan.", e);
        }
    }
}
