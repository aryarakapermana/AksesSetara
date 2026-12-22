package com.aksessetara.repository.fallback;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.UserRole;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.interfaces.AuthRepository;
import com.aksessetara.service.AuthException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory authentication repository for offline/demo mode before Supabase .env is configured.
 * Stores SHA-256 password digests rather than plaintext passwords.
 */
public class SimulationAuthRepository implements AuthRepository {

    private record StoredAccount(User user, String passwordHash) {
    }

    private final Map<String, StoredAccount> accountsByEmail = new ConcurrentHashMap<>();

    public SimulationAuthRepository() {
        seedAccount("usr-haikal-001", "Haikal Azril", "haikalsunda@gmail.com", "aksessetara123",
                UserRole.MEMBER, AccessibilityPreference.WHEELCHAIR);
        seedAccount("usr-nadia-001", "Nadia Putri", "nadia@email.com", "aksessetara123",
                UserRole.MEMBER, AccessibilityPreference.WHEELCHAIR);
        seedAccount("usr-admin-001", "Admin AksesSetara", "admin@aksessetara.id", "admin123",
                UserRole.ADMIN, AccessibilityPreference.COMPANION);
    }

    private void seedAccount(String id, String name, String email, String rawPassword,
                             UserRole role, AccessibilityPreference preference) {
        User user = new User(id, name, email, role, preference);
        accountsByEmail.put(normalizeEmail(email), new StoredAccount(user, hashPassword(rawPassword)));
    }

    @Override
    public UserSession register(String fullName, String email, String password, AccessibilityPreference preference) {
        String key = normalizeEmail(email);
        User newUser = new User(
                UUID.randomUUID().toString(),
                fullName.trim(),
                key,
                UserRole.MEMBER,
                preference != null ? preference : AccessibilityPreference.WHEELCHAIR
        );
        StoredAccount existing = accountsByEmail.putIfAbsent(key, new StoredAccount(newUser, hashPassword(password)));
        if (existing != null) {
            throw new AuthException("Email sudah terdaftar. Silakan masuk di halaman Login.");
        }
        return new UserSession(newUser, "sim-access-" + UUID.randomUUID(), "sim-refresh-" + UUID.randomUUID(), true);
    }

    @Override
    public UserSession login(String email, String password, boolean rememberSession) {
        String key = normalizeEmail(email);
        StoredAccount account = accountsByEmail.get(key);
        if (account == null || !account.passwordHash().equals(hashPassword(password))) {
            throw new AuthException("Email atau kata sandi tidak sesuai");
        }
        return new UserSession(
                account.user(),
                "sim-access-" + UUID.randomUUID(),
                "sim-refresh-" + UUID.randomUUID(),
                rememberSession
        );
    }

    @Override
    public void logout(String accessToken) {
        // No remote revocation required for local simulation tokens
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String hashPassword(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
