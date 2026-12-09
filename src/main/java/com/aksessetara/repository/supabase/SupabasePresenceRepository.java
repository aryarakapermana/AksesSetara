package com.aksessetara.repository.supabase;

import com.aksessetara.api.ApiException;
import com.aksessetara.api.JsonUtil;
import com.aksessetara.api.SupabaseHttpClient;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.fallback.SimulationPresenceRepository;
import com.aksessetara.repository.interfaces.PresenceRepository;
import com.aksessetara.service.SessionManager;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Supabase RPC/PostgREST implementation of PresenceRepository.
 */
public class SupabasePresenceRepository implements PresenceRepository {

    private final SupabaseHttpClient http;
    private final SessionManager sessionManager;
    private final SimulationPresenceRepository fallback;

    public SupabasePresenceRepository(SupabaseHttpClient http,
                                      SessionManager sessionManager,
                                      SimulationPresenceRepository fallback) {
        this.http = http;
        this.sessionManager = sessionManager;
        this.fallback = fallback;
    }

    private String token() {
        return sessionManager.getCurrentSession().map(UserSession::getAccessToken).orElse("");
    }

    @Override
    public List<PresencePoint> findPublicPresencePoints() {
        try {
            String resp = http.post("/rest/v1/rpc/get_public_presence_points", "{}", token(), null);
            return JsonUtil.parsePresencePoints(resp);
        } catch (ApiException e) {
            return fallback.findPublicPresencePoints();
        }
    }

    @Override
    public void updateUserPresence(String userId, AccessibilityPreference preference, boolean sharePresence,
                                   Double latitude, Double longitude, AssistanceStatus assistanceStatus) {
        AccessibilityPreference resolvedPref = preference != null ? preference : AccessibilityPreference.WHEELCHAIR;
        AssistanceStatus resolvedStatus = assistanceStatus != null ? assistanceStatus : AssistanceStatus.NONE;
        String encodedId = URLEncoder.encode(userId != null ? userId : "", StandardCharsets.UTF_8);

        Map<String, Object> body = new HashMap<>();
        body.put("accessibility_preference", resolvedPref.name());
        body.put("share_presence", sharePresence);
        body.put("presence_lat", latitude);
        body.put("presence_lng", longitude);
        body.put("assistance_status", resolvedStatus.name());

        http.patch("/rest/v1/users?user_id=eq." + encodedId, JsonUtil.gson().toJson(body), token(), null);
    }
}
