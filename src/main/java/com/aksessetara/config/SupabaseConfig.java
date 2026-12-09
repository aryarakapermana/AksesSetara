package com.aksessetara.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads Supabase HTTPS REST API configuration from .env or environment variables.
 * Never embeds service_role keys or database passwords.
 */
public final class SupabaseConfig {

    private final String supabaseUrl;
    private final String supabaseAnonKey;

    public SupabaseConfig() {
        this(Path.of(".env"));
    }

    public SupabaseConfig(Path envFile) {
        Map<String, String> envMap = loadDotEnv(envFile);
        this.supabaseUrl = resolve("SUPABASE_URL", envMap);
        this.supabaseAnonKey = resolve("SUPABASE_ANON_KEY", envMap);
    }

    public boolean isConfigured() {
        return supabaseUrl != null
                && !supabaseUrl.isBlank()
                && !supabaseUrl.contains("your-project-id")
                && supabaseUrl.startsWith("https://")
                && supabaseAnonKey != null
                && !supabaseAnonKey.isBlank()
                && !supabaseAnonKey.contains("your-supabase-anon-key");
    }

    public String getSupabaseUrl() {
        return supabaseUrl != null ? supabaseUrl.replaceAll("/+$", "") : "";
    }

    public String getSupabaseAnonKey() {
        return supabaseAnonKey != null ? supabaseAnonKey : "";
    }

    private static String resolve(String key, Map<String, String> envMap) {
        String sys = System.getenv(key);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        return envMap.getOrDefault(key, "").trim();
    }

    private static Map<String, String> loadDotEnv(Path envFile) {
        Map<String, String> map = new HashMap<>();
        if (envFile == null || !Files.exists(envFile)) {
            return map;
        }
        try {
            List<String> lines = Files.readAllLines(envFile);
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || !trimmed.contains("=")) {
                    continue;
                }
                int idx = trimmed.indexOf('=');
                String k = trimmed.substring(0, idx).trim();
                String v = trimmed.substring(idx + 1).trim();
                if (v.length() >= 2
                        && ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'")))) {
                    v = v.substring(1, v.length() - 1);
                }
                map.put(k, v);
            }
        } catch (IOException ignored) {
            // Fall back to Simulation mode if .env cannot be read
        }
        return map;
    }
}
