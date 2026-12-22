package com.aksessetara.repository.supabase;

import com.aksessetara.api.ApiException;
import com.aksessetara.api.JsonUtil;
import com.aksessetara.api.SupabaseHttpClient;
import com.aksessetara.model.FacilityBookmark;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.fallback.SimulationBookmarkRepository;
import com.aksessetara.repository.interfaces.BookmarkRepository;
import com.aksessetara.service.SessionManager;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Supabase PostgREST implementation of BookmarkRepository with automatic offline simulation fallback.
 */
public class SupabaseBookmarkRepository implements BookmarkRepository {

    private final SupabaseHttpClient http;
    private final SessionManager sessionManager;
    private final SimulationBookmarkRepository fallback;

    public SupabaseBookmarkRepository(SupabaseHttpClient http,
                                      SessionManager sessionManager,
                                      SimulationBookmarkRepository fallback) {
        this.http = http;
        this.sessionManager = sessionManager;
        this.fallback = fallback;
    }

    private String token() {
        return sessionManager.getCurrentSession()
                .map(UserSession::getAccessToken)
                .orElse(null);
    }

    @Override
    public List<FacilityBookmark> findByUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return List.of();
        }
        try {
            String encodedUser = URLEncoder.encode(userId, StandardCharsets.UTF_8);
            String json = http.get(
                    "/rest/v1/user_bookmarks?select=*&user_id=eq." + encodedUser + "&order=updated_at.desc",
                    token()
            );
            return JsonUtil.parseBookmarks(json);
        } catch (ApiException e) {
            return fallback.findByUserId(userId);
        }
    }

    @Override
    public FacilityBookmark saveBookmark(String userId, long facilityId, String personalNote) {
        String safeNote = personalNote != null ? personalNote.trim() : "";
        if (safeNote.length() > FacilityBookmark.MAX_NOTE_LENGTH) {
            safeNote = safeNote.substring(0, FacilityBookmark.MAX_NOTE_LENGTH);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user_id", userId);
        payload.put("facility_id", facilityId);
        payload.put("personal_note", safeNote);
        payload.put("updated_at", Instant.now().toString());

        try {
            String resp = http.post(
                    "/rest/v1/user_bookmarks?on_conflict=user_id,facility_id",
                    JsonUtil.gson().toJson(payload),
                    token(),
                    "resolution=merge-duplicates,return=representation"
            );
            List<FacilityBookmark> saved = JsonUtil.parseBookmarks(resp);
            if (!saved.isEmpty()) {
                return saved.get(0);
            }
            return new FacilityBookmark(0, userId, facilityId, safeNote, Instant.now().toString(), Instant.now().toString());
        } catch (ApiException e) {
            return fallback.saveBookmark(userId, facilityId, safeNote);
        }
    }

    @Override
    public void deleteBookmark(String userId, long facilityId) {
        if (userId == null || userId.isBlank()) {
            return;
        }
        try {
            String encodedUser = URLEncoder.encode(userId, StandardCharsets.UTF_8);
            http.delete(
                    "/rest/v1/user_bookmarks?user_id=eq." + encodedUser + "&facility_id=eq." + facilityId,
                    token()
            );
        } catch (ApiException e) {
            fallback.deleteBookmark(userId, facilityId);
        }
    }
}
