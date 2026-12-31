package com.aksessetara;

import com.aksessetara.api.JsonUtil;
import com.aksessetara.api.SupabaseHttpClient;
import com.aksessetara.config.SupabaseConfig;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.model.PresencePoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SupabaseIntegrationTest {

    @Test
    void supabaseConfigParsesValidDotEnvAndRejectsPlaceholders(@TempDir Path tempDir) throws Exception {
        Path placeholderEnv = tempDir.resolve("placeholder.env");
        Files.writeString(placeholderEnv, "SUPABASE_URL=https://your-project-id.supabase.co\nSUPABASE_ANON_KEY=your-supabase-anon-key\n");
        assertFalse(new SupabaseConfig(placeholderEnv).isConfigured());

        Path validEnv = tempDir.resolve("valid.env");
        Files.writeString(validEnv, "SUPABASE_URL=https://demo.supabase.co/\nSUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiJ9.demo\n");
        SupabaseConfig config = new SupabaseConfig(validEnv);
        assertTrue(config.isConfigured());
        assertEquals("https://demo.supabase.co", config.getSupabaseUrl());

        Path missingEnv = tempDir.resolve("missing.env");
        Path resolved = SupabaseConfig.resolveFirstExistingEnvFile(List.of(missingEnv, validEnv));
        assertEquals(validEnv, resolved);

        Path localEnv = tempDir.resolve("local.env");
        Files.writeString(localEnv, "SUPABASE_URL=http://127.0.0.1:54321/\nSUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiJ9.local\n");
        SupabaseConfig localConfig = new SupabaseConfig(localEnv);
        assertTrue(localConfig.isConfigured());
        assertEquals("http://127.0.0.1:54321", localConfig.getSupabaseUrl());

        Path insecureRemoteEnv = tempDir.resolve("insecure.env");
        Files.writeString(insecureRemoteEnv, "SUPABASE_URL=http://example.com\nSUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiJ9.remote\n");
        assertFalse(new SupabaseConfig(insecureRemoteEnv).isConfigured());
    }

    @Test
    void jsonUtilParsesFacilitiesAndPresencePoints() {
        String facJson = """
                [
                  {
                    "facility_id": 1,
                    "category_id": 1,
                    "facility_name": "Stasiun MRT Bundaran HI",
                    "address": "Jl. M.H. Thamrin",
                    "city": "Jakarta Pusat",
                    "latitude": -6.1918,
                    "longitude": 106.8231,
                    "publication_status": "PUBLISHED",
                    "facility_categories": { "category_name": "Transportasi" },
                    "facility_accessibility": [
                      {
                        "feature_id": 1,
                        "availability": "AVAILABLE",
                        "notes": "Pintu utara",
                        "accessibility_features": { "feature_code": "RAMP", "feature_name": "Ramp" }
                      }
                    ]
                  }
                ]
                """;

        List<Facility> facilities = JsonUtil.parseFacilities(facJson);
        assertEquals(1, facilities.size());
        assertEquals("Transportasi", facilities.get(0).getCategoryName());
        assertEquals(PublicationStatus.PUBLISHED, facilities.get(0).getPublicationStatus());
        assertEquals(AvailabilityStatus.AVAILABLE, facilities.get(0).getAccessibilityItems().get(0).getAvailability());

        String presJson = """
                [
                  {
                    "presence_id_hash": "abc123",
                    "accessibility_preference": "WHEELCHAIR",
                    "presence_lat": -6.1932,
                    "presence_lng": 106.8214,
                    "assistance_status": "NEEDS_ASSISTANCE",
                    "updated_at": "2026-12-09T01:00:00Z"
                  }
                ]
                """;

        List<PresencePoint> points = JsonUtil.parsePresencePoints(presJson);
        assertEquals(1, points.size());
        assertEquals(AccessibilityPreference.WHEELCHAIR, points.get(0).getAccessibilityPreference());
        assertEquals(AssistanceStatus.NEEDS_ASSISTANCE, points.get(0).getAssistanceStatus());
    }

    @Test
    void jsonUtilAndSupabaseConfigHandleEdgeCasesSafely(@TempDir Path tempDir) throws Exception {
        assertTrue(JsonUtil.parseFacilities("").isEmpty());
        assertTrue(JsonUtil.parsePresencePoints(null).isEmpty());

        Path malformedQuoteEnv = tempDir.resolve("quote.env");
        Files.writeString(malformedQuoteEnv, "SUPABASE_URL=\"\nSUPABASE_ANON_KEY='\n");
        SupabaseConfig config = new SupabaseConfig(malformedQuoteEnv);
        assertFalse(config.isConfigured());

        assertEquals("anon.jwt.token",
                SupabaseHttpClient.resolveBearerToken("sim-access-12345", "anon.jwt.token"));
        assertEquals("user.jwt.token",
                SupabaseHttpClient.resolveBearerToken("user.jwt.token", "anon.jwt.token"));

        assertTrue(SupabaseHttpClient.shouldAttemptTokenRefresh(
                "/rest/v1/user_bookmarks", "user.jwt.token", "anon.jwt.token"));
        assertFalse(SupabaseHttpClient.shouldAttemptTokenRefresh(
                "/auth/v1/token?grant_type=refresh_token", "user.jwt.token", "anon.jwt.token"));
        assertFalse(SupabaseHttpClient.shouldAttemptTokenRefresh(
                "/rest/v1/facilities", "anon.jwt.token", "anon.jwt.token"));
        assertFalse(SupabaseHttpClient.shouldAttemptTokenRefresh(
                "/rest/v1/facilities", "sim-access-12345", "anon.jwt.token"));
    }
}
