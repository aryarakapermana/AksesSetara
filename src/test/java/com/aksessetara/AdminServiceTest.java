package com.aksessetara;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.repository.fallback.SimulationAuthRepository;
import com.aksessetara.repository.fallback.SimulationDataStore;
import com.aksessetara.repository.fallback.SimulationFacilityRepository;
import com.aksessetara.service.AuthService;
import com.aksessetara.service.FacilityService;
import com.aksessetara.service.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class AdminServiceTest {

    private Preferences prefs;
    private SessionManager sessionManager;
    private AuthService authService;
    private SimulationDataStore store;
    private FacilityService facilityService;

    @BeforeEach
    void setUp() {
        prefs = Preferences.userRoot().node("com/aksessetara/admin-test/" + UUID.randomUUID());
        sessionManager = new SessionManager(prefs);
        authService = new AuthService(new SimulationAuthRepository(), sessionManager);
        store = new SimulationDataStore();
        facilityService = new FacilityService(new SimulationFacilityRepository(store), sessionManager);
    }

    @AfterEach
    void tearDown() throws Exception {
        prefs.removeNode();
    }

    @Test
    void adminCanPublishAndSaveFacilityDirectly() {
        authService.login("admin@aksessetara.id", "admin123", false);

        Facility rsBudi = facilityService.findByIdAsync(3L).join().orElseThrow();
        String originalNote = rsBudi.getAccessibilityItems().isEmpty()
                ? "" : rsBudi.getAccessibilityItems().get(0).getNotes();
        rsBudi.setPublicationStatus(PublicationStatus.PUBLISHED);
        rsBudi.setLastVerifiedAt("2026-12-22T06:00:00Z");
        Facility saved = facilityService.saveFacilityAsync(rsBudi).join();

        assertEquals(PublicationStatus.PUBLISHED, saved.getPublicationStatus());
        assertEquals("2026-12-22T06:00:00Z", saved.getLastVerifiedAt());
        Facility reloaded = facilityService.findByIdAsync(3L).join().orElseThrow();
        assertEquals(PublicationStatus.PUBLISHED, reloaded.getPublicationStatus());
        if (!reloaded.getAccessibilityItems().isEmpty()) {
            assertEquals(originalNote, reloaded.getAccessibilityItems().get(0).getNotes());
        }
    }

    @Test
    void memberCannotMutateFacilitiesAndAdminValidatesCoordinatesAndFeatureCode() {
        authService.register("Member Uji", "member-fac@example.com", "rahasia123", AccessibilityPreference.WHEELCHAIR);

        Facility sample = new Facility();
        sample.setFacilityName("Halte Uji");
        sample.setLatitude(-6.19);
        sample.setLongitude(106.82);

        CompletionException memberEx = assertThrows(CompletionException.class,
                () -> facilityService.saveFacilityAsync(sample).join());
        assertInstanceOf(SecurityException.class, memberEx.getCause());

        authService.login("admin@aksessetara.id", "admin123", false);

        sample.setLatitude(99.0);
        CompletionException latEx = assertThrows(CompletionException.class,
                () -> facilityService.saveFacilityAsync(sample).join());
        assertInstanceOf(IllegalArgumentException.class, latEx.getCause());

        AccessibilityFeature invalidFeat = new AccessibilityFeature(0, "   ", "Ramp Baru", "");
        CompletionException featEx = assertThrows(CompletionException.class,
                () -> facilityService.saveFeatureAsync(invalidFeat).join());
        assertInstanceOf(IllegalArgumentException.class, featEx.getCause());
    }
}
