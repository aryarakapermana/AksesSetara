package com.aksessetara.service;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.UserRole;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;

import java.util.Optional;
import java.util.prefs.Preferences;

/**
 * Manages active and persisted One-Time Login sessions using Java Preferences.
 */
public class SessionManager {

    private static final String DEFAULT_NODE = "com/aksessetara/session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";
    private static final String KEY_PREFERENCE = "accessibility_preference";
    private static final String KEY_SHARE_PRESENCE = "share_presence";
    private static final String KEY_ASSISTANCE_STATUS = "assistance_status";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_REMEMBER = "remember_session";

    private final Preferences preferences;
    private UserSession currentSession;

    public SessionManager() {
        this(Preferences.userRoot().node(DEFAULT_NODE));
    }

    public SessionManager(Preferences preferences) {
        this.preferences = preferences;
    }

    public synchronized void setSession(UserSession session) {
        this.currentSession = session;
        if (session == null || session.getUser() == null) {
            clearPersistedSession();
            return;
        }
        if (session.isRememberSession()) {
            persistSession(session);
        } else {
            clearPersistedSession();
        }
    }

    public synchronized Optional<UserSession> getCurrentSession() {
        return Optional.ofNullable(currentSession);
    }

    public synchronized Optional<UserSession> restoreSession() {
        if (currentSession != null) {
            return Optional.of(currentSession);
        }
        boolean remember = preferences.getBoolean(KEY_REMEMBER, false);
        String userId = preferences.get(KEY_USER_ID, "");
        String email = preferences.get(KEY_EMAIL, "");
        if (!remember || userId.isBlank() || email.isBlank()) {
            return Optional.empty();
        }

        User user = new User(
                userId,
                preferences.get(KEY_FULL_NAME, "Pengguna AksesSetara"),
                email,
                UserRole.fromString(preferences.get(KEY_ROLE, UserRole.MEMBER.name())),
                AccessibilityPreference.fromString(
                        preferences.get(KEY_PREFERENCE, AccessibilityPreference.WHEELCHAIR.name()))
        );
        user.setSharePresence(preferences.getBoolean(KEY_SHARE_PRESENCE, false));
        user.setAssistanceStatus(AssistanceStatus.fromString(
                preferences.get(KEY_ASSISTANCE_STATUS, AssistanceStatus.NONE.name())));

        currentSession = new UserSession(
                user,
                preferences.get(KEY_ACCESS_TOKEN, ""),
                preferences.get(KEY_REFRESH_TOKEN, ""),
                true
        );
        return Optional.of(currentSession);
    }

    public synchronized void clearSession() {
        currentSession = null;
        clearPersistedSession();
    }

    private void persistSession(UserSession session) {
        User user = session.getUser();
        preferences.put(KEY_USER_ID, safe(user.getUserId()));
        preferences.put(KEY_FULL_NAME, safe(user.getFullName()));
        preferences.put(KEY_EMAIL, safe(user.getEmail()));
        preferences.put(KEY_ROLE, user.getRole().name());
        preferences.put(KEY_PREFERENCE, user.getAccessibilityPreference().name());
        preferences.putBoolean(KEY_SHARE_PRESENCE, user.isSharePresence());
        preferences.put(KEY_ASSISTANCE_STATUS, user.getAssistanceStatus().name());
        preferences.put(KEY_ACCESS_TOKEN, safe(session.getAccessToken()));
        preferences.put(KEY_REFRESH_TOKEN, safe(session.getRefreshToken()));
        preferences.putBoolean(KEY_REMEMBER, true);
    }

    private void clearPersistedSession() {
        preferences.remove(KEY_USER_ID);
        preferences.remove(KEY_FULL_NAME);
        preferences.remove(KEY_EMAIL);
        preferences.remove(KEY_ROLE);
        preferences.remove(KEY_PREFERENCE);
        preferences.remove(KEY_SHARE_PRESENCE);
        preferences.remove(KEY_ASSISTANCE_STATUS);
        preferences.remove(KEY_ACCESS_TOKEN);
        preferences.remove(KEY_REFRESH_TOKEN);
        preferences.putBoolean(KEY_REMEMBER, false);
    }

    private static String safe(String value) {
        return value != null ? value : "";
    }
}
