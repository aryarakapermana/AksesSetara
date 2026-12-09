package com.aksessetara.repository.fallback;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.repository.interfaces.PresenceRepository;

import java.util.List;

public class SimulationPresenceRepository implements PresenceRepository {

    private final SimulationDataStore store;

    public SimulationPresenceRepository(SimulationDataStore store) {
        this.store = store;
    }

    @Override
    public List<PresencePoint> findPublicPresencePoints() {
        return store.getPresencePoints();
    }

    @Override
    public void updateUserPresence(String userId, AccessibilityPreference preference, boolean sharePresence,
                                   Double latitude, Double longitude, AssistanceStatus assistanceStatus) {
        store.upsertUserPresence(userId, preference, sharePresence, latitude, longitude, assistanceStatus);
    }
}
