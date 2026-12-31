package com.aksessetara.config;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.ArrayList;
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
        this(resolveDefaultEnvFile());
    }

    public SupabaseConfig(Path envFile) {
        Map<String, String> envMap = loadDotEnv(envFile);
        this.supabaseUrl = resolve("SUPABASE_URL", envMap);
        this.supabaseAnonKey = resolve("SUPABASE_ANON_KEY", envMap);
    }

    public static Path resolveDefaultEnvFile() {
        List<Path> candidates = new ArrayList<>();
        candidates.add(Path.of(".env"));
        candidates.add(Path.of("app", ".env"));

        String jpackageAppPath = System.getProperty("jpackage.app-path");
        if (jpackageAppPath != null && !jpackageAppPath.isBlank()) {
            Path exeDir = Path.of(jpackageAppPath).toAbsolutePath().getParent();
            if (exeDir != null) {
                candidates.add(exeDir.resolve(".env"));
                candidates.add(exeDir.resolve("app").resolve(".env"));
            }
        }

        try {
            CodeSource codeSource = SupabaseConfig.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                Path codePath = Path.of(codeSource.getLocation().toURI()).toAbsolutePath();
                Path dir = Files.isDirectory(codePath) ? codePath : codePath.getParent();
                if (dir != null) {
                    candidates.add(dir.resolve(".env"));
                    if (dir.getParent() != null) {
                        candidates.add(dir.getParent().resolve(".env"));
                    }
                }
            }
        } catch (URISyntaxException | SecurityException | IllegalArgumentException ignored) {
            // Fall back to working directory .env if code source path cannot be resolved
        }

        return resolveFirstExistingEnvFile(candidates);
    }

    public static Path resolveFirstExistingEnvFile(List<Path> candidates) {
        if (candidates != null) {
            for (Path candidate : candidates) {
                if (candidate != null && Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
        }
        return Path.of(".env");
    }

    public boolean isConfigured() {
        return supabaseUrl != null
                && !supabaseUrl.isBlank()
                && !supabaseUrl.contains("your-project-id")
                && isAllowedEndpointUrl(supabaseUrl)
                && supabaseAnonKey != null
                && !supabaseAnonKey.isBlank()
                && !supabaseAnonKey.contains("your-supabase-anon-key");
    }

    private static boolean isAllowedEndpointUrl(String url) {
        String trimmed = url.trim();
        String lower = trimmed.toLowerCase(java.util.Locale.ROOT);
        if (lower.startsWith("https://")) {
            return true;
        }
        if (lower.startsWith("http://")) {
            try {
                String host = java.net.URI.create(trimmed).getHost();
                return "127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host);
            } catch (IllegalArgumentException ignored) {
                return false;
            }
        }
        return false;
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
