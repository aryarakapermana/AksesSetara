package com.aksessetara.model;

/**
 * Represents an authenticated user session for One-Time Login persistence.
 */
public class UserSession {

    private final User user;
    private final String accessToken;
    private final String refreshToken;
    private final boolean rememberSession;

    public UserSession(User user, String accessToken, String refreshToken, boolean rememberSession) {
        this.user = user;
        this.accessToken = accessToken != null ? accessToken : "";
        this.refreshToken = refreshToken != null ? refreshToken : "";
        this.rememberSession = rememberSession;
    }

    public User getUser() {
        return user;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public boolean isRememberSession() {
        return rememberSession;
    }
}
