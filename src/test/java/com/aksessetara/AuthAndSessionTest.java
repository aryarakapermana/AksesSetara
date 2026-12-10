package com.aksessetara;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.UserRole;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.fallback.SimulationAuthRepository;
import com.aksessetara.service.AuthException;
import com.aksessetara.service.AuthService;
import com.aksessetara.service.SessionManager;
import com.aksessetara.util.ValidationUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class AuthAndSessionTest {

    private Preferences testPrefs;
    private SessionManager sessionManager;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        testPrefs = Preferences.userRoot().node("com/aksessetara/test/" + UUID.randomUUID());
        sessionManager = new SessionManager(testPrefs);
        authService = new AuthService(new SimulationAuthRepository(), sessionManager);
    }

    @AfterEach
    void tearDown() throws Exception {
        testPrefs.removeNode();
    }

    @Test
    void validationRejectsInvalidInputs() {
        assertTrue(ValidationUtil.isBlank("   "));
        assertFalse(ValidationUtil.isValidEmail("bukan-email"));
        assertTrue(ValidationUtil.isValidEmail("nadia@email.com"));
        assertFalse(ValidationUtil.isValidPassword("1234567"));
        assertTrue(ValidationUtil.isValidPassword("12345678"));
    }

    @Test
    void registerAutoLogsInAndPersistsSessionForNextLaunch() {
        UserSession session = authService.register(
                "Budi Santoso",
                "budi@example.com",
                "rahasia123",
                AccessibilityPreference.LOW_VISION
        );

        assertEquals(UserRole.MEMBER, session.getUser().getRole());
        assertEquals(AccessibilityPreference.LOW_VISION, session.getUser().getAccessibilityPreference());
        assertTrue(session.isRememberSession());

        // Simulate app restart with a fresh SessionManager reading the same Preferences node
        SessionManager restartedSessionManager = new SessionManager(testPrefs);
        Optional<UserSession> restored = restartedSessionManager.restoreSession();
        assertTrue(restored.isPresent());
        assertEquals("budi@example.com", restored.get().getUser().getEmail());
        assertEquals(AccessibilityPreference.LOW_VISION, restored.get().getUser().getAccessibilityPreference());
    }

    @Test
    void registerRejectsDuplicateEmailAndShortPassword() {
        assertThrows(AuthException.class, () ->
                authService.register("Nadia", "nadia@email.com", "rahasia123", AccessibilityPreference.WHEELCHAIR));
        assertThrows(AuthException.class, () ->
                authService.register("Budi", "new@email.com", "1234567", AccessibilityPreference.WHEELCHAIR));
    }

    @Test
    void loginSupportsAdminAndRespectsRememberSessionFlag() {
        UserSession adminSession = authService.login("admin@aksessetara.id", "admin123", false);
        assertTrue(adminSession.getUser().isAdmin());
        assertFalse(adminSession.isRememberSession());

        SessionManager freshAfterRestart = new SessionManager(testPrefs);
        assertTrue(freshAfterRestart.restoreSession().isEmpty());

        authService.login("nadia@email.com", "aksessetara123", true);
        assertTrue(freshAfterRestart.restoreSession().isPresent());

        authService.logout();
        SessionManager afterLogout = new SessionManager(testPrefs);
        assertTrue(afterLogout.restoreSession().isEmpty());
    }

    @Test
    void loginFailsWithClearMessageOnWrongCredentials() {
        AuthException ex = assertThrows(AuthException.class, () ->
                authService.login("nadia@email.com", "salah123", true));
        assertEquals("Email atau kata sandi tidak sesuai", ex.getMessage());
    }

    @Test
    void logoutAsyncClearsSessionImmediatelyAndRefreshPreservesOfflineSession() {
        authService.login("nadia@email.com", "aksessetara123", true);
        Optional<UserSession> refreshed = authService.refreshSessionAsync().join();
        assertTrue(refreshed.isPresent());
        assertEquals("nadia@email.com", refreshed.get().getUser().getEmail());

        authService.logoutAsync().join();
        assertTrue(authService.getCurrentSession().isEmpty());
        assertTrue(new SessionManager(testPrefs).restoreSession().isEmpty());
    }
}
