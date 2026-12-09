package com.aksessetara.repository.interfaces;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.model.UserSession;

import java.util.Optional;

/**
 * Abstraction for authentication persistence (Supabase Auth API or local simulation fallback).
 */
public interface AuthRepository {

    UserSession register(String fullName, String email, String password, AccessibilityPreference preference);

    UserSession login(String email, String password, boolean rememberSession);

    default Optional<UserSession> refreshSession(String refreshToken, boolean rememberSession) {
        return Optional.empty();
    }

    void logout(String accessToken);
}
