package com.aksessetara.api;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.UserRole;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

/**
 * Client for Supabase GoTrue Auth REST API (/auth/v1) and user profile sync.
 */
public class AuthApiClient {

    private final SupabaseHttpClient http;

    public AuthApiClient(SupabaseHttpClient http) {
        this.http = http;
    }

    public UserSession signUp(String fullName, String email, String password, AccessibilityPreference preference) {
        AccessibilityPreference resolvedPref = preference != null ? preference : AccessibilityPreference.WHEELCHAIR;
        String safeName = fullName != null ? fullName.trim() : "";
        String safeEmail = email != null ? email.trim() : "";

        String body = JsonUtil.gson().toJson(Map.of(
                "email", safeEmail,
                "password", password,
                "data", Map.of("full_name", safeName)
        ));
        String resp = http.post("/auth/v1/signup", body, null, null);
        JsonObject root = JsonParser.parseString(resp).getAsJsonObject();

        String accessToken = JsonUtil.str(root, "access_token");
        String refreshToken = JsonUtil.str(root, "refresh_token");
        JsonObject authUser = root.has("user") && root.get("user").isJsonObject()
                ? root.getAsJsonObject("user") : root;
        String userId = JsonUtil.str(authUser, "id");

        User user = new User(userId, safeName, safeEmail, UserRole.MEMBER, resolvedPref);
        if (!accessToken.isBlank() && !userId.isBlank()) {
            String profileBody = JsonUtil.gson().toJson(Map.of(
                    "user_id", userId,
                    "full_name", safeName,
                    "email", safeEmail,
                    "role", "MEMBER",
                    "accessibility_preference", resolvedPref.name()
            ));
            http.post("/rest/v1/users?on_conflict=user_id", profileBody, accessToken, "resolution=merge-duplicates");
        }
        return new UserSession(user, accessToken, refreshToken, true);
    }

    public UserSession signIn(String email, String password, boolean rememberSession) {
        String safeEmail = email != null ? email.trim() : "";
        String body = JsonUtil.gson().toJson(Map.of(
                "email", safeEmail,
                "password", password
        ));
        String resp = http.post("/auth/v1/token?grant_type=password", body, null, null);
        JsonObject root = JsonParser.parseString(resp).getAsJsonObject();

        String accessToken = JsonUtil.str(root, "access_token");
        String refreshToken = JsonUtil.str(root, "refresh_token");
        JsonObject authUser = root.has("user") && root.get("user").isJsonObject()
                ? root.getAsJsonObject("user") : root;
        String userId = JsonUtil.str(authUser, "id");

        User profile = fetchProfile(userId, safeEmail, accessToken);
        return new UserSession(profile, accessToken, refreshToken, rememberSession);
    }

    public Optional<UserSession> refreshSession(String refreshToken, boolean rememberSession) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return Optional.empty();
        }
        String body = JsonUtil.gson().toJson(Map.of("refresh_token", refreshToken));
        String resp = http.post("/auth/v1/token?grant_type=refresh_token", body, null, null);
        JsonObject root = JsonParser.parseString(resp).getAsJsonObject();

        String newAccessToken = JsonUtil.str(root, "access_token");
        String newRefreshToken = JsonUtil.str(root, "refresh_token");
        JsonObject authUser = root.has("user") && root.get("user").isJsonObject()
                ? root.getAsJsonObject("user") : root;
        String userId = JsonUtil.str(authUser, "id");
        String email = JsonUtil.str(authUser, "email");
        if (newAccessToken.isBlank() || userId.isBlank()) {
            return Optional.empty();
        }

        User profile = fetchProfile(userId, email, newAccessToken);
        return Optional.of(new UserSession(
                profile,
                newAccessToken,
                newRefreshToken.isBlank() ? refreshToken : newRefreshToken,
                rememberSession
        ));
    }

    public void signOut(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            return;
        }
        try {
            http.post("/auth/v1/logout", "{}", accessToken, null);
        } catch (ApiException ignored) {
            // Local session is still cleared even if remote revocation fails offline
        }
    }

    private User fetchProfile(String userId, String email, String accessToken) {
        if (userId == null || userId.isBlank()) {
            return new User("", email, email, UserRole.MEMBER, AccessibilityPreference.WHEELCHAIR);
        }
        String encodedId = URLEncoder.encode(userId, StandardCharsets.UTF_8);
        String resp = http.get("/rest/v1/users?user_id=eq." + encodedId + "&select=*", accessToken);
        JsonArray arr = JsonUtil.parseArray(resp);
        if (arr.isEmpty() || !arr.get(0).isJsonObject()) {
            return new User(userId, email, email, UserRole.MEMBER, AccessibilityPreference.WHEELCHAIR);
        }
        JsonObject p = arr.get(0).getAsJsonObject();
        User user = new User(
                userId,
                JsonUtil.str(p, "full_name"),
                JsonUtil.str(p, "email"),
                UserRole.fromString(JsonUtil.str(p, "role")),
                AccessibilityPreference.fromString(JsonUtil.str(p, "accessibility_preference"))
        );
        user.setSharePresence(p.has("share_presence") && !p.get("share_presence").isJsonNull()
                && p.get("share_presence").getAsBoolean());
        user.setAssistanceStatus(AssistanceStatus.fromString(JsonUtil.str(p, "assistance_status")));
        return user;
    }
}
