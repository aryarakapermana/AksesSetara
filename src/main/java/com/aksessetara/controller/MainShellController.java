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

        profileChipLabel.setText("◉  " + user.getFullName());
        sidebarSectionLabel.setText(isAdmin ? "RUANG ADMIN" : "RUANG BERSAMA");
        adminNavGroup.setVisible(isAdmin);
        adminNavGroup.setManaged(isAdmin);

        sessionBadgeLabel.setText(session.isRememberSession()
                ? "✓  Sesi Aktif · Tidak perlu login ulang"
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
        showPendingModuleNotice(navAdminFacilitiesButton, "Kelola Fasilitas & Titik Peta",
                "Manajemen KPI, tabel fasilitas, dan pemilih koordinat Admin akan hadir di Fase 5.");
    }

    @FXML
    public void handleOpenAdminReports() {
        showPendingModuleNotice(navAdminReportsButton, "Laporan & Audit Lapangan (Admin)",
                "Manajemen laporan audit dan riwayat status Admin akan hadir di Fase 5.");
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
        AppContext.getInstance().getAuthService().logout();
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
            view.setOpacity(0.0);
            FadeTransition fade = new FadeTransition(Duration.millis(200), view);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.play();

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

    private void showPendingModuleNotice(Button activeButton, String title, String message) {
        setActiveNav(activeButton);
        VBox box = new VBox(12.0);
        box.getStyleClass().add("card-surface");
        box.setMaxWidth(580.0);
        box.setMaxHeight(VBox.USE_PREF_SIZE);
        box.setStyle("-fx-padding: 28;");

        Label heading = new Label(title);
        heading.getStyleClass().add("heading-xl");

        Label body = new Label(message);
        body.getStyleClass().add("body-text");
        body.setWrapText(true);

        Button backBtn = new Button("←  Kembali ke Peta Aksesibilitas");
        backBtn.getStyleClass().add("btn-primary");
        backBtn.setOnAction(e -> handleOpenMaps());

        box.getChildren().addAll(heading, body, backBtn);
        contentArea.getChildren().setAll(box);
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
