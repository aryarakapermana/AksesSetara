package com.aksessetara.service;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.interfaces.PresenceRepository;
import com.aksessetara.util.AsyncUiRunner;

import java.util.concurrent.CompletableFuture;

/**
 * Manages user accessibility preferences and opt-in disability presence sharing.
 */
public class PreferenceService {

    private final PresenceRepository presenceRepository;
    private final SessionManager sessionManager;
    private final MapService mapService;

    public PreferenceService(PresenceRepository presenceRepository,
                             SessionManager sessionManager,
                             MapService mapService) {
        this.presenceRepository = presenceRepository;
        this.sessionManager = sessionManager;
        this.mapService = mapService;
    }

    public CompletableFuture<User> updatePreferencesAsync(AccessibilityPreference preference,
                                                        boolean sharePresence,
                                                        boolean needsAssistance) {
        return AsyncUiRunner.supplyAsync(() -> {
            UserSession session = sessionManager.getCurrentSession()
                    .orElseThrow(() -> new IllegalStateException("Tidak ada sesi aktif."));
            User user = session.getUser();
            if (user.isAdmin()) {
                throw new IllegalStateException("Akun admin tidak memiliki preferensi disabilitas.");
            }
            user.setAccessibilityPreference(preference);
            user.setSharePresence(sharePresence);

            AssistanceStatus status = !sharePresence
                    ? AssistanceStatus.NONE
                    : (needsAssistance ? AssistanceStatus.NEEDS_ASSISTANCE : AssistanceStatus.NONE);
            user.setAssistanceStatus(status);

            double lat = mapService.getUserLatitude();
            double lng = mapService.getUserLongitude();
            user.setPresenceLatitude(lat);
            user.setPresenceLongitude(lng);

            presenceRepository.updateUserPresence(
                    user.getUserId(), preference, sharePresence, lat, lng, status);

            sessionManager.setSession(new UserSession(
                    user, session.getAccessToken(), session.getRefreshToken(), session.isRememberSession()));
            return user;
        });
    }

    public CompletableFuture<Void> syncPresenceLocationIfSharedAsync() {
        return AsyncUiRunner.supplyAsync(() -> {
            UserSession session = sessionManager.getCurrentSession().orElse(null);
            if (session == null || session.getUser() == null
                    || session.getUser().isAdmin()
                    || !session.getUser().isSharePresence()) {
                return null;
            }
            User user = session.getUser();
            double lat = mapService.getUserLatitude();
            double lng = mapService.getUserLongitude();
            user.setPresenceLatitude(lat);
            user.setPresenceLongitude(lng);
            presenceRepository.updateUserPresence(
                    user.getUserId(),
                    user.getAccessibilityPreference(),
                    true,
                    lat,
                    lng,
                    user.getAssistanceStatus()
            );
            return null;
        });
    }
}
