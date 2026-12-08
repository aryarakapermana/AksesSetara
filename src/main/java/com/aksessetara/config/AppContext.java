package com.aksessetara.config;

import com.aksessetara.navigation.ViewNavigator;
import com.aksessetara.repository.fallback.SimulationAuthRepository;
import com.aksessetara.repository.interfaces.AuthRepository;
import com.aksessetara.service.AuthService;
import com.aksessetara.service.SessionManager;

/**
 * Simple dependency container wiring services and navigation across JavaFX controllers.
 */
public final class AppContext {

    private static AppContext instance;

    private final SessionManager sessionManager;
    private final AuthRepository authRepository;
    private final AuthService authService;
    private final ViewNavigator navigator;

    private AppContext(ViewNavigator navigator) {
        this.navigator = navigator;
        this.sessionManager = new SessionManager();
        this.authRepository = new SimulationAuthRepository();
        this.authService = new AuthService(authRepository, sessionManager);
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

    public AuthService getAuthService() {
        return authService;
    }

    public ViewNavigator getNavigator() {
        return navigator;
    }
}
