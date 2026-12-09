package com.aksessetara.repository.interfaces;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.model.PresencePoint;

import java.util.List;

public interface PresenceRepository {

    List<PresencePoint> findPublicPresencePoints();

    void updateUserPresence(String userId,
                            AccessibilityPreference preference,
                            boolean sharePresence,
                            Double latitude,
                            Double longitude,
                            AssistanceStatus assistanceStatus);
}
