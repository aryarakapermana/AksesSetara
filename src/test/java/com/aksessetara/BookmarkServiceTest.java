package com.aksessetara;

import com.aksessetara.api.JsonUtil;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.model.FacilityBookmark;
import com.aksessetara.repository.fallback.SimulationAuthRepository;
import com.aksessetara.repository.fallback.SimulationBookmarkRepository;
import com.aksessetara.repository.fallback.SimulationDataStore;
import com.aksessetara.repository.fallback.SimulationFacilityRepository;
import com.aksessetara.service.AuthService;
import com.aksessetara.service.BookmarkService;
import com.aksessetara.service.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class BookmarkServiceTest {

    private Preferences prefs;
    private SessionManager sessionManager;
    private AuthService authService;
    private BookmarkService bookmarkService;

    @BeforeEach
    void setUp() {
        prefs = Preferences.userRoot().node("com/aksessetara/bookmark-test/" + UUID.randomUUID());
        sessionManager = new SessionManager(prefs);
        authService = new AuthService(new SimulationAuthRepository(), sessionManager);
        SimulationDataStore store = new SimulationDataStore();
        bookmarkService = new BookmarkService(
                new SimulationBookmarkRepository(store),
                new SimulationFacilityRepository(store),
                sessionManager
        );
    }

    @AfterEach
    void tearDown() throws Exception {
        prefs.removeNode();
    }

    @Test
    void memberCanCreateUpdateListAndDeleteFavoriteFacilities() {
        authService.register("Haikal Azril", "haikal-fav@example.com", "rahasia123", AccessibilityPreference.WHEELCHAIR);

        FacilityBookmark saved = bookmarkService.saveOrUpdateBookmarkAsync(1L, "Pintu utara landai").join();
        assertEquals(1L, saved.getFacilityId());
        assertEquals("Pintu utara landai", saved.getPersonalNote());

        List<FacilityBookmark> list = bookmarkService.getMyBookmarksAsync().join();
        assertEquals(1, list.size());
        assertNotNull(list.get(0).getFacility());
        assertEquals("Stasiun MRT Bundaran HI", list.get(0).getFacility().getFacilityName());
        assertEquals(Set.of(1L), bookmarkService.getMyBookmarkedFacilityIdsAsync().join());

        // Update personal note on the same facility without duplicating
        FacilityBookmark updated = bookmarkService.saveOrUpdateBookmarkAsync(1L, "Lift dekat pintu B").join();
        assertEquals("Lift dekat pintu B", updated.getPersonalNote());
        assertEquals(1, bookmarkService.getMyBookmarksAsync().join().size());

        bookmarkService.removeBookmarkAsync(1L).join();
        assertTrue(bookmarkService.getMyBookmarksAsync().join().isEmpty());
    }

    @Test
    void adminCannotUsePersonalBookmarksAndLongNoteIsRejected() {
        authService.login("admin@aksessetara.id", "admin123", false);

        CompletionException adminEx = assertThrows(CompletionException.class,
                () -> bookmarkService.saveOrUpdateBookmarkAsync(1L, "Catatan").join());
        assertInstanceOf(SecurityException.class, adminEx.getCause());
        assertTrue(bookmarkService.getMyBookmarkedFacilityIdsAsync().join().isEmpty());

        authService.register("Haikal Azril", "haikal-len@example.com", "rahasia123", AccessibilityPreference.LOW_VISION);
        String tooLong = "a".repeat(FacilityBookmark.MAX_NOTE_LENGTH + 1);
        CompletionException lenEx = assertThrows(CompletionException.class,
                () -> bookmarkService.saveOrUpdateBookmarkAsync(1L, tooLong).join());
        assertInstanceOf(IllegalArgumentException.class, lenEx.getCause());
    }

    @Test
    void jsonUtilParsesBookmarksPayloadSafely() {
        String json = """
                [
                  {
                    "bookmark_id": 7,
                    "user_id": "usr-001",
                    "facility_id": 1,
                    "personal_note": "Akses kursi roda lewat lobby timur",
                    "created_at": "2026-12-22T01:00:00Z",
                    "updated_at": "2026-12-22T01:05:00Z"
                  }
                ]
                """;
        List<FacilityBookmark> parsed = JsonUtil.parseBookmarks(json);
        assertEquals(1, parsed.size());
        assertEquals(7L, parsed.get(0).getBookmarkId());
        assertEquals(1L, parsed.get(0).getFacilityId());
        assertEquals("Akses kursi roda lewat lobby timur", parsed.get(0).getPersonalNote());
        assertTrue(JsonUtil.parseBookmarks("").isEmpty());
    }
}
