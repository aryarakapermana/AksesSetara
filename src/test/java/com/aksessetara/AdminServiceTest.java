package com.aksessetara;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.model.Report;
import com.aksessetara.repository.fallback.SimulationAuthRepository;
import com.aksessetara.repository.fallback.SimulationDataStore;
import com.aksessetara.repository.fallback.SimulationFacilityRepository;
import com.aksessetara.repository.fallback.SimulationReportRepository;
import com.aksessetara.service.AdminReportService;
import com.aksessetara.service.AuthService;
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
    private AdminReportService adminReportService;

    @BeforeEach
    void setUp() {
        prefs = Preferences.userRoot().node("com/aksessetara/admin-test/" + UUID.randomUUID());
        sessionManager = new SessionManager(prefs);
        authService = new AuthService(new SimulationAuthRepository(), sessionManager);
        store = new SimulationDataStore();
        adminReportService = new AdminReportService(new SimulationReportRepository(store), sessionManager);
    }

    @AfterEach
    void tearDown() throws Exception {
        prefs.removeNode();
    }

    @Test
    void memberCannotAccessAdminReports() {
        authService.register("Member Uji", "member-uji@example.com", "123456", AccessibilityPreference.WHEELCHAIR);
        CompletionException ex = assertThrows(CompletionException.class,
                () -> adminReportService.getAllReportsAsync().join());
        assertInstanceOf(SecurityException.class, ex.getCause());
    }

    @Test
    void adminCanResolveAuditAndPublishFacilityAtomically() {
        authService.login("admin@aksessetara.id", "admin123", false);

        Report updated = adminReportService.updateReportStatusAsync(
                1L, ReportStatus.RESOLVED, "Terverifikasi lengkap oleh Admin", true).join();
        assertEquals(ReportStatus.RESOLVED, updated.getStatus());

        SimulationFacilityRepository facRepo = new SimulationFacilityRepository(store);
        Facility rsBudi = facRepo.findById(3L).orElseThrow();
        assertEquals(PublicationStatus.PUBLISHED, rsBudi.getPublicationStatus());
        assertFalse(adminReportService.getHistoryAsync(1L).join().isEmpty());
    }
}
