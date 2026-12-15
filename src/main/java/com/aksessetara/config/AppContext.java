package com.aksessetara.config;

import com.aksessetara.api.AuthApiClient;
import com.aksessetara.api.OsmApiClient;
import com.aksessetara.api.SupabaseHttpClient;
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
import com.aksessetara.repository.supabase.SupabaseAuthRepository;
import com.aksessetara.repository.supabase.SupabaseFacilityRepository;
import com.aksessetara.repository.supabase.SupabasePresenceRepository;
import com.aksessetara.repository.supabase.SupabaseReportRepository;
import com.aksessetara.service.AdminReportService;
import com.aksessetara.service.AuthService;
import com.aksessetara.service.DisplayAccessibilityManager;
import com.aksessetara.service.FacilityService;
import com.aksessetara.service.MapService;
import com.aksessetara.service.PreferenceService;
import com.aksessetara.service.ProfileAvatarService;
import com.aksessetara.service.SessionManager;

/**
 * Central dependency container wiring Supabase REST repositories (when .env is configured)
 * or offline Simulation repositories across JavaFX controllers.
 */
public final class AppContext {

    private static AppContext instance;

    private final SupabaseConfig supabaseConfig;
    private final SessionManager sessionManager;
    private final DisplayAccessibilityManager displayAccessibilityManager;
    private final ProfileAvatarService profileAvatarService;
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
        this.supabaseConfig = new SupabaseConfig();
        this.sessionManager = new SessionManager();
        this.displayAccessibilityManager = new DisplayAccessibilityManager();
        this.profileAvatarService = new ProfileAvatarService();
        this.simulationDataStore = new SimulationDataStore();
        if (this.navigator != null) {
            this.navigator.setDisplayAccessibilityManager(this.displayAccessibilityManager);
        }

        SimulationFacilityRepository simFac = new SimulationFacilityRepository(simulationDataStore);
        SimulationPresenceRepository simPres = new SimulationPresenceRepository(simulationDataStore);
        SimulationReportRepository simRep = new SimulationReportRepository(simulationDataStore);

        if (supabaseConfig.isConfigured()) {
            SupabaseHttpClient http = new SupabaseHttpClient(supabaseConfig);
            this.authRepository = new SupabaseAuthRepository(new AuthApiClient(http));
            this.facilityRepository = new SupabaseFacilityRepository(http, sessionManager, simFac);
            this.presenceRepository = new SupabasePresenceRepository(http, sessionManager, simPres);
            this.reportRepository = new SupabaseReportRepository(http, sessionManager, simRep);
        } else {
            this.authRepository = new SimulationAuthRepository();
            this.facilityRepository = simFac;
            this.presenceRepository = simPres;
            this.reportRepository = simRep;
        }

        this.osmApiClient = new OsmApiClient();
        this.authService = new AuthService(authRepository, sessionManager);
        this.facilityService = new FacilityService(facilityRepository, sessionManager);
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

    public boolean isCloudMode() {
        return supabaseConfig.isConfigured();
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public DisplayAccessibilityManager getDisplayAccessibilityManager() {
        return displayAccessibilityManager;
    }

    public ProfileAvatarService getProfileAvatarService() {
        return profileAvatarService;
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
