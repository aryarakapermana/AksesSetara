package com.aksessetara.config;

import com.aksessetara.api.OsmApiClient;
import com.aksessetara.navigation.ViewNavigator;
import com.aksessetara.repository.fallback.SimulationAuthRepository;
import com.aksessetara.repository.fallback.SimulationDataStore;
import com.aksessetara.repository.fallback.SimulationFacilityRepository;
import com.aksessetara.repository.fallback.SimulationPresenceRepository;
import com.aksessetara.repository.fallback.SimulationReportRepository;
import com.aksessetara.repository.interfaces.AuthRepository;
import com.aksessetara.repository.interfaces.FacilityRepository;
import com.aksessetara.repository.interfaces.PresenceRepository;
import com.aksessetara.repository.interfaces.ReportRepository;
import com.aksessetara.service.AdminReportService;
import com.aksessetara.service.AuthService;
import com.aksessetara.service.FacilityService;
import com.aksessetara.service.MapService;
import com.aksessetara.service.PreferenceService;
import com.aksessetara.service.SessionManager;

/**
 * Central dependency container wiring services, repositories, and navigation across JavaFX controllers.
 */
public final class AppContext {

    private static AppContext instance;

    private final SessionManager sessionManager;
    private final SimulationDataStore simulationDataStore;
    private final AuthRepository authRepository;
    private final FacilityRepository facilityRepository;
    private final PresenceRepository presenceRepository;
    private final ReportRepository reportRepository;
    private final OsmApiClient osmApiClient;
    private final AuthService authService;
    private final FacilityService facilityService;
    private final MapService mapService;
    private final PreferenceService preferenceService;
    private final AdminReportService adminReportService;
    private final ViewNavigator navigator;

    private AppContext(ViewNavigator navigator) {
        this.navigator = navigator;
        this.sessionManager = new SessionManager();
        this.simulationDataStore = new SimulationDataStore();
        this.authRepository = new SimulationAuthRepository();
        this.facilityRepository = new SimulationFacilityRepository(simulationDataStore);
        this.presenceRepository = new SimulationPresenceRepository(simulationDataStore);
        this.reportRepository = new SimulationReportRepository(simulationDataStore);
        this.osmApiClient = new OsmApiClient();
        this.authService = new AuthService(authRepository, sessionManager);
        this.facilityService = new FacilityService(facilityRepository);
        this.mapService = new MapService(facilityRepository, presenceRepository, osmApiClient);
        this.preferenceService = new PreferenceService(presenceRepository, sessionManager, mapService);
        this.adminReportService = new AdminReportService(reportRepository, sessionManager);
    }

    public static synchronized void initialize(ViewNavigator navigator) {
        instance = new AppContext(navigator);
    }

    public static synchronized AppContext getInstance() {
        if (instance == null) {
            throw new IllegalStateException("AppContext has not been initialized.");
        }
        return instance;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public SimulationDataStore getSimulationDataStore() {
        return simulationDataStore;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public FacilityService getFacilityService() {
        return facilityService;
    }

    public MapService getMapService() {
        return mapService;
    }

    public PreferenceService getPreferenceService() {
        return preferenceService;
    }

    public AdminReportService getAdminReportService() {
        return adminReportService;
    }

    public ViewNavigator getNavigator() {
        return navigator;
    }
}
