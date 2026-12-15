package com.aksessetara.repository.supabase;

import com.aksessetara.api.ApiException;
import com.aksessetara.api.AuthApiClient;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.interfaces.AuthRepository;
import com.aksessetara.service.AuthException;

import java.util.Optional;

/**
 * Supabase REST implementation of AuthRepository.
 */
public class SupabaseAuthRepository implements AuthRepository {

    private final AuthApiClient authApiClient;

    public SupabaseAuthRepository(AuthApiClient authApiClient) {
        this.authApiClient = authApiClient;
    }

    @Override
    public UserSession register(String fullName, String email, String password, AccessibilityPreference preference) {
        try {
            return authApiClient.signUp(fullName, email, password, preference);
        } catch (ApiException e) {
            throw new AuthException("Registrasi Supabase gagal: " + e.getMessage());
        }
    }

    @Override
    public UserSession login(String email, String password, boolean rememberSession) {
        try {
            return authApiClient.signIn(email, password, rememberSession);
        } catch (ApiException e) {
            String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
            if (msg.contains("email not confirmed") || msg.contains("email_not_confirmed")) {
                throw new AuthException("Email belum dikonfirmasi. Cek kotak masuk email Anda terlebih dahulu.");
            }
            if (e.getStatusCode() == 400 || e.getStatusCode() == 401) {
                throw new AuthException("Email atau kata sandi tidak sesuai");
            }
            throw new AuthException("Gagal terhubung ke Supabase: " + e.getMessage());
        }
    }

    @Override
    public Optional<UserSession> refreshSession(String refreshToken, boolean rememberSession) {
        try {
            return authApiClient.refreshSession(refreshToken, rememberSession);
        } catch (ApiException e) {
            // Preserve local One-Time Login session when offline or unreachable
            return Optional.empty();
        }
    }

    @Override
    public void logout(String accessToken) {
        authApiClient.signOut(accessToken);
    }
}
