package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.model.Facility;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Optional;

/**
 * Main authenticated application shell hosting the 80px header, 220px Navy sidebar, and dynamic workspace.
 */
public class MainShellController {

    @FXML
    private TextField globalSearchField;

    @FXML
    private Label sessionBadgeLabel;

    @FXML
    private Label profileChipLabel;

    @FXML
    private Label sidebarSectionLabel;

    @FXML
    private VBox adminNavGroup;

    @FXML
    private Button navMapsButton;

    @FXML
    private Button navCatalogButton;

    @FXML
    private Button navPrefsButton;

    @FXML
    private Button navAdminFacilitiesButton;

    @FXML
    private Button navAdminReportsButton;

    @FXML
    private StackPane contentArea;

    @FXML
    private void initialize() {
        Optional<UserSession> sessionOpt = AppContext.getInstance().getAuthService().getCurrentSession();
        if (sessionOpt.isEmpty() || sessionOpt.get().getUser() == null) {
            AppContext.getInstance().getNavigator().showLogin();
            return;
        }

        UserSession session = sessionOpt.get();
        User user = session.getUser();
        boolean isAdmin = user.isAdmin();

        String displayName = user.getFullName() != null && !user.getFullName().isBlank()
                ? user.getFullName() : "Pengguna AksesSetara";
        profileChipLabel.setText("◉  " + displayName);
        sidebarSectionLabel.setText(isAdmin ? "RUANG ADMIN" : "RUANG BERSAMA");
        adminNavGroup.setVisible(isAdmin);
        adminNavGroup.setManaged(isAdmin);

        sessionBadgeLabel.setText(session.isRememberSession()
                ? "✓  Sesi Aktif · Tidak perlu masuk ulang"
                : "✓  Sesi Sementara · Berlaku hingga aplikasi ditutup");

        handleOpenMaps();
    }

    @FXML
    private void handleGlobalSearch() {
        String query = globalSearchField.getText();
        DashboardMapsController mapsController = loadWorkspaceView("/fxml/dashboard-maps.fxml", navMapsButton);
        if (mapsController != null) {
            mapsController.searchAndCenter(query);
        }
    }

    @FXML
    public void handleOpenMaps() {
        loadWorkspaceView("/fxml/dashboard-maps.fxml", navMapsButton);
    }

    @FXML
    public void handleOpenCatalog() {
        loadWorkspaceView("/fxml/facility-catalog.fxml", navCatalogButton);
    }

    @FXML
    public void handleOpenPreferences() {
        loadWorkspaceView("/fxml/accessibility-preferences.fxml", navPrefsButton);
    }

    @FXML
    public void handleOpenAdminFacilities() {
        if (!isCurrentUserAdmin()) {
            return;
        }
        loadWorkspaceView("/fxml/admin-facilities.fxml", navAdminFacilitiesButton);
    }

    @FXML
    public void handleOpenAdminReports() {
        if (!isCurrentUserAdmin()) {
            return;
        }
        loadWorkspaceView("/fxml/admin-reports.fxml", navAdminReportsButton);
    }

    private boolean isCurrentUserAdmin() {
        return AppContext.getInstance().getAuthService().getCurrentSession()
                .map(UserSession::getUser)
                .map(User::isAdmin)
                .orElse(false);
    }

    public void openFacilityDetail(Facility facility) {
        if (facility == null) {
            return;
        }
        FacilityDetailController detailController = loadWorkspaceView("/fxml/facility-detail.fxml", navCatalogButton);
        if (detailController != null) {
            detailController.setFacility(facility);
        }
    }

    public void openMapsWithRouteTo(Facility facility) {
        if (facility == null) {
            return;
        }
        DashboardMapsController mapsController = loadWorkspaceView("/fxml/dashboard-maps.fxml", navMapsButton);
        if (mapsController != null) {
            mapsController.routeToFacility(facility);
        }
    }

    @FXML
    private void handleLogout() {
        AppContext.getInstance().getAuthService().logoutAsync();
        AppContext.getInstance().getNavigator().showLogin();
    }

    private <T> T loadWorkspaceView(String fxmlPath, Button activeButton) {
        setActiveNav(activeButton);
        URL resource = getClass().getResource(fxmlPath);
        if (resource == null) {
            return null;
        }
        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Node view = loader.load();
            Object controller = loader.getController();
            injectShellReference(controller);

            contentArea.getChildren().setAll(view);
            boolean reduceMotion = AppContext.getInstance().getDisplayAccessibilityManager().isReduceMotion();
            if (reduceMotion) {
                view.setOpacity(1.0);
            } else {
                view.setOpacity(0.0);
                FadeTransition fade = new FadeTransition(Duration.millis(200), view);
                fade.setFromValue(0.0);
                fade.setToValue(1.0);
                fade.play();
            }

            @SuppressWarnings("unchecked")
            T typed = (T) controller;
            return typed;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load workspace view: " + fxmlPath, e);
        }
    }

    private void injectShellReference(Object controller) {
        if (controller instanceof DashboardMapsController mapsController) {
            mapsController.setMainShellController(this);
        } else if (controller instanceof FacilityCatalogController catalogController) {
            catalogController.setMainShellController(this);
        } else if (controller instanceof FacilityDetailController detailController) {
            detailController.setMainShellController(this);
        }
    }

    private void setActiveNav(Button activeButton) {
        List<Button> buttons = List.of(
                navMapsButton, navCatalogButton, navPrefsButton,
                navAdminFacilitiesButton, navAdminReportsButton
        );
        for (Button btn : buttons) {
            if (btn == null) {
                continue;
            }
            btn.getStyleClass().removeAll("nav-item", "nav-item-active");
            btn.getStyleClass().add(btn == activeButton ? "nav-item-active" : "nav-item");
        }
    }
}
