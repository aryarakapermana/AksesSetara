package com.aksessetara;

import com.aksessetara.config.AppConfig;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.CoordinateAccuracy;
import com.aksessetara.enums.DataConfidence;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.enums.UserRole;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.model.User;
import com.aksessetara.service.DisplayAccessibilityManager;
import com.aksessetara.service.ProfileAvatarService;
import com.aksessetara.util.FeatureIconFactory;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class ModelAndEnumTest {

    @Test
    void appConfigMatchesFigmaCanvasAndPalette() {
        assertEquals(1280.0, AppConfig.DEFAULT_WIDTH);
        assertEquals(800.0, AppConfig.DEFAULT_HEIGHT);
        assertEquals("#00105B", AppConfig.COLOR_NAVY);
        assertEquals("#6061B6", AppConfig.COLOR_INDIGO);
        assertEquals("#C9B5E0", AppConfig.COLOR_LAVENDER);
        assertEquals("#FCF9EC", AppConfig.COLOR_CREAM);
    }

    @Test
    void enumsHandleNullBlankAndUnknownSafely() {
        assertEquals(UserRole.MEMBER, UserRole.fromString(null));
        assertEquals(UserRole.ADMIN, UserRole.fromString(" admin "));
        assertEquals(AvailabilityStatus.UNKNOWN, AvailabilityStatus.fromString("invalid"));
        assertEquals(AvailabilityStatus.UNKNOWN, AvailabilityStatus.fromString("none"));
        assertEquals("Belum ada data", AvailabilityStatus.UNKNOWN.getDisplayLabel());
        assertEquals(AvailabilityStatus.AVAILABLE, AvailabilityStatus.fromString("AVAILABLE"));
        assertEquals(CoordinateAccuracy.APPROX_CITY, CoordinateAccuracy.fromString("approx_city"));
        assertEquals(DataConfidence.PARTIAL, DataConfidence.fromString("PARTIAL"));
        assertEquals(PublicationStatus.PENDING, PublicationStatus.fromString(""));
        assertEquals(AssistanceStatus.NEEDS_ASSISTANCE, AssistanceStatus.fromString("needs_assistance"));
        assertEquals(AccessibilityPreference.LOW_VISION,
                AccessibilityPreference.fromString("Low vision / penglihatan rendah"));
    }

    @Test
    void userRoleDefaultsAndAdminCheckWork() {
        User member = new User("u1", "Nadia Putri", "nadia@email.com", null, null);
        assertEquals(UserRole.MEMBER, member.getRole());
        assertEquals(AccessibilityPreference.WHEELCHAIR, member.getAccessibilityPreference());
        assertFalse(member.isAdmin());

        member.setRole(UserRole.ADMIN);
        assertTrue(member.isAdmin());
    }

    @Test
    void facilityEncapsulatesAccessibilityListAndDetectsAvailableFeatures() {
        Facility facility = new Facility();
        facility.setFacilityId(1L);
        facility.setFacilityName("Stasiun MRT Bundaran HI");

        List<FacilityAccessibility> items = new ArrayList<>();
        items.add(new FacilityAccessibility(1L, 1L, "RAMP", "Ramp", AvailabilityStatus.AVAILABLE, "Pintu masuk utara"));
        items.add(new FacilityAccessibility(1L, 2L, "BRAILLE", "Informasi Braille", AvailabilityStatus.UNKNOWN, null));
        facility.setAccessibilityItems(items);

        items.clear();
        assertEquals(2, facility.getAccessibilityItems().size());
        assertTrue(facility.hasAvailableFeature("RAMP"));
        assertFalse(facility.hasAvailableFeature("BRAILLE"));
        assertEquals(DataConfidence.PARTIAL, facility.resolveDataConfidence());
        assertTrue(facility.matchesPreference(AccessibilityPreference.WHEELCHAIR));
        assertFalse(facility.matchesPreference(AccessibilityPreference.LOW_VISION));
        assertEquals("", facility.getAccessibilityItems().get(1).getNotes());
        assertThrows(UnsupportedOperationException.class, () -> facility.getAccessibilityItems().clear());
    }

    @Test
    void displayAccessibilityManagerPersistsWcagSettings() throws Exception {
        Preferences prefs = Preferences.userRoot().node("com/aksessetara/test/display/" + UUID.randomUUID());
        try {
            DisplayAccessibilityManager manager = new DisplayAccessibilityManager(prefs);
            assertEquals(DisplayAccessibilityManager.SCALE_STANDARD, manager.getTextScale());
            assertFalse(manager.isHighContrast());
            assertFalse(manager.isReduceMotion());

            manager.updateSettings(150, true, true);
            DisplayAccessibilityManager reloaded = new DisplayAccessibilityManager(prefs);
            assertEquals(DisplayAccessibilityManager.SCALE_XLARGE, reloaded.getTextScale());
            assertTrue(reloaded.isHighContrast());
            assertTrue(reloaded.isReduceMotion());
        } finally {
            prefs.removeNode();
        }
    }

    @Test
    void presencePointPreservesDefaults() {
        PresencePoint point = new PresencePoint("hash-1", null, -6.1918, 106.8231, null, "now");
        assertEquals(AccessibilityPreference.WHEELCHAIR, point.getAccessibilityPreference());
        assertEquals(AssistanceStatus.NONE, point.getAssistanceStatus());
    }

    @Test
    void profileAvatarServiceValidatesPersistsAndRemovesAvatars() throws Exception {
        Preferences prefs = Preferences.userRoot().node("com/aksessetara/test/avatar/" + UUID.randomUUID());
        Path tempDir = Files.createTempDirectory("aksessetara-avatar-test");
        try {
            ProfileAvatarService service = new ProfileAvatarService(prefs, tempDir);
            assertEquals("HA", ProfileAvatarService.computeInitials("Haikal Azril"));
            assertEquals("AR", ProfileAvatarService.computeInitials("aryakeren"));

            Path invalidFile = tempDir.resolve("bad.txt");
            Files.writeString(invalidFile, "not an image");
            assertThrows(IllegalArgumentException.class, () -> service.saveAvatar("usr-1", invalidFile));

            Path samplePng = tempDir.resolve("sample.png");
            Files.write(samplePng, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            Path saved = service.saveAvatar("usr-1", samplePng);
            assertTrue(Files.isRegularFile(saved));
            assertEquals(saved, service.getAvatarPath("usr-1").orElseThrow());

            service.removeAvatar("usr-1");
            assertTrue(service.getAvatarPath("usr-1").isEmpty());
            assertFalse(Files.exists(saved));
        } finally {
            prefs.removeNode();
            try (var stream = Files.walk(tempDir)) {
                stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }

    @Test
    void featureIconFactoryResolvesDistinctSvgPathsForAllEightFeatures() {
        String[] codes = {
                "RAMP", "LIFT", "ACCESSIBLE_TOILET", "GUIDING_BLOCK",
                "BRAILLE", "AUDIO_LOOP", "BISINDO", "RUANG_SELA"
        };
        java.util.Set<String> uniquePaths = new java.util.HashSet<>();
        for (String code : codes) {
            String path = FeatureIconFactory.resolvePathData(code, null);
            assertNotNull(path);
            assertFalse(path.isBlank());
            uniquePaths.add(path);
        }
        assertEquals(8, uniquePaths.size());
        assertEquals(FeatureIconFactory.resolvePathData("RAMP", null),
                FeatureIconFactory.resolvePathData("", "Jalur landai / Ramp"));
        assertFalse(FeatureIconFactory.resolvePathData(null, "Fitur Baru").isBlank());
    }
}
