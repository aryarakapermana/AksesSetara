package com.aksessetara.api;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.UserRole;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Map;

/**
 * Client for Supabase GoTrue Auth REST API (/auth/v1) and user profile sync.
 */
public class AuthApiClient {

    private final SupabaseHttpClient http;

    public AuthApiClient(SupabaseHttpClient http) {
        this.http = http;
    }

    public UserSession signUp(String fullName, String email, String password, AccessibilityPreference preference) {
        String body = JsonUtil.gson().toJson(Map.of(
                "email", email.trim(),
                "password", password,
                "data", Map.of("full_name", fullName.trim())
        ));
        String resp = http.post("/auth/v1/signup", body, null, null);
        JsonObject root = JsonParser.parseString(resp).getAsJsonObject();

        String accessToken = JsonUtil.str(root, "access_token");
        String refreshToken = JsonUtil.str(root, "refresh_token");
        JsonObject authUser = root.has("user") && root.get("user").isJsonObject()
                ? root.getAsJsonObject("user") : root;
        String userId = JsonUtil.str(authUser, "id");

        User user = new User(userId, fullName.trim(), email.trim(), UserRole.MEMBER, preference);
        if (!accessToken.isBlank() && !userId.isBlank()) {
            String profileBody = JsonUtil.gson().toJson(Map.of(
                    "user_id", userId,
                    "full_name", fullName.trim(),
                    "email", email.trim(),
                    "role", "MEMBER",
                    "accessibility_preference", preference.name()
            ));
            http.post("/rest/v1/users", profileBody, accessToken, "resolution=merge-duplicates");
        }
        return new UserSession(user, accessToken, refreshToken, true);
    }

    public UserSession signIn(String email, String password, boolean rememberSession) {
        String body = JsonUtil.gson().toJson(Map.of(
                "email", email.trim(),
                "password", password
        ));
        String resp = http.post("/auth/v1/token?grant_type=password", body, null, null);
        JsonObject root = JsonParser.parseString(resp).getAsJsonObject();

        String accessToken = JsonUtil.str(root, "access_token");
        String refreshToken = JsonUtil.str(root, "refresh_token");
        JsonObject authUser = root.getAsJsonObject("user");
        String userId = JsonUtil.str(authUser, "id");

        User profile = fetchProfile(userId, email.trim(), accessToken);
        return new UserSession(profile, accessToken, refreshToken, rememberSession);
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
        String resp = http.get("/rest/v1/users?user_id=eq." + userId + "&select=*", accessToken);
        JsonArray arr = JsonParser.parseString(resp).getAsJsonArray();
        if (arr.isEmpty()) {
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
