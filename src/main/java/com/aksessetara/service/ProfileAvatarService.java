package com.aksessetara.service;

import com.aksessetara.util.AsyncUiRunner;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.prefs.Preferences;

/**
 * Persists per-user profile avatar images locally under ~/.aksessetara/avatars
 * with strict file-type and size validation.
 */
public class ProfileAvatarService {

    public static final long MAX_AVATAR_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");
    private static final String DEFAULT_NODE = "com/aksessetara/avatars";

    private final Preferences preferences;
    private final Path avatarsDir;

    public ProfileAvatarService() {
        this(
                Preferences.userRoot().node(DEFAULT_NODE),
                Path.of(System.getProperty("user.home", "."), ".aksessetara", "avatars")
        );
    }

    public ProfileAvatarService(Preferences preferences, Path avatarsDir) {
        this.preferences = preferences;
        this.avatarsDir = avatarsDir;
    }

    public CompletableFuture<Path> saveAvatarAsync(String userId, Path sourceFile) {
        return AsyncUiRunner.supplyAsync(() -> saveAvatar(userId, sourceFile));
    }

    public Path saveAvatar(String userId, Path sourceFile) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("Identitas akun tidak valid.");
        }
        if (sourceFile == null || !Files.isRegularFile(sourceFile)) {
            throw new IllegalArgumentException("File gambar tidak ditemukan.");
        }
        String ext = extractExtension(sourceFile.getFileName().toString());
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Format gambar harus PNG, JPG, JPEG, atau WEBP.");
        }
        try {
            long size = Files.size(sourceFile);
            if (size <= 0 || size > MAX_AVATAR_BYTES) {
                throw new IllegalArgumentException("Ukuran gambar maksimal 5 MB.");
            }
            Files.createDirectories(avatarsDir);
            String key = safeKey(userId);
            deleteExistingFile(key);

            Path target = avatarsDir.resolve(key + "." + ext);
            try (InputStream in = Files.newInputStream(sourceFile)) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            preferences.put(key, target.toAbsolutePath().toString());
            return target;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan foto profil: " + e.getMessage(), e);
        }
    }

    public Optional<Path> getAvatarPath(String userId) {
        if (userId == null || userId.isBlank()) {
            return Optional.empty();
        }
        String saved = preferences.get(safeKey(userId), "");
        if (saved.isBlank()) {
            return Optional.empty();
        }
        Path path = Path.of(saved);
        return Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
    }

    public CompletableFuture<Void> removeAvatarAsync(String userId) {
        return AsyncUiRunner.supplyAsync(() -> {
            removeAvatar(userId);
            return null;
        });
    }

    public void removeAvatar(String userId) {
        if (userId == null || userId.isBlank()) {
            return;
        }
        String key = safeKey(userId);
        deleteExistingFile(key);
        preferences.remove(key);
    }

    public static String computeInitials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "AS";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            String single = parts[0];
            return single.substring(0, Math.min(2, single.length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private void deleteExistingFile(String key) {
        String existing = preferences.get(key, "");
        if (existing != null && !existing.isBlank()) {
            try {
                Files.deleteIfExists(Path.of(existing));
            } catch (IOException ignored) {
                // Non-fatal cleanup
            }
        }
    }

    private static String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String safeKey(String userId) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(userId.trim().getBytes(StandardCharsets.UTF_8));
            return "av_" + HexFormat.of().formatHex(hash).substring(0, 24);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
