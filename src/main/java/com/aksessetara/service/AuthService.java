package com.aksessetara.service;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.interfaces.AuthRepository;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.ValidationUtil;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Orchestrates registration (instant auto-login), One-Time Login, session restoration, and logout.
 */
public class AuthService {

    private final AuthRepository authRepository;
    private final SessionManager sessionManager;

    public AuthService(AuthRepository authRepository, SessionManager sessionManager) {
        this.authRepository = authRepository;
        this.sessionManager = sessionManager;
    }

    public CompletableFuture<UserSession> registerAsync(String fullName, String email, String password,
                                                        AccessibilityPreference preference) {
        return AsyncUiRunner.supplyAsync(() -> register(fullName, email, password, preference));
    }

    public UserSession register(String fullName, String email, String password, AccessibilityPreference preference) {
        if (ValidationUtil.isBlank(fullName)) {
            throw new AuthException("Nama lengkap wajib diisi.");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            throw new AuthException("Format email tidak valid.");
        }
        if (!ValidationUtil.isValidPassword(password)) {
            throw new AuthException("Kata sandi minimal " + ValidationUtil.MIN_PASSWORD_LENGTH + " karakter.");
        }

        UserSession session = authRepository.register(fullName, email, password, preference);
        sessionManager.setSession(session);
        return session;
    }

    public CompletableFuture<UserSession> loginAsync(String email, String password, boolean rememberSession) {
        return AsyncUiRunner.supplyAsync(() -> login(email, password, rememberSession));
    }

    public UserSession login(String email, String password, boolean rememberSession) {
        if (!ValidationUtil.isValidEmail(email)) {
            throw new AuthException("Format email tidak valid.");
        }
        if (ValidationUtil.isBlank(password)) {
            throw new AuthException("Kata sandi wajib diisi.");
        }

        UserSession session = authRepository.login(email, password, rememberSession);
        sessionManager.setSession(session);
        return session;
    }

    public Optional<UserSession> restoreSession() {
        return sessionManager.restoreSession();
    }

    public Optional<UserSession> getCurrentSession() {
        return sessionManager.getCurrentSession();
    }

    public void logout() {
        sessionManager.getCurrentSession().ifPresent(s -> authRepository.logout(s.getAccessToken()));
        sessionManager.clearSession();
    }
}
