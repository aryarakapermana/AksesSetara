package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/**
 * Controller for the Phase 2 post-authentication shell validating persistent One-Time Login and role separation.
 */
public class SessionHomeController {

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
    private Label welcomeHeadingLabel;

    @FXML
    private Label roleBadgeLabel;

    @FXML
    private Label nameInfoLabel;

    @FXML
    private Label emailInfoLabel;

    @FXML
    private Label preferenceInfoLabel;

    @FXML
    private Label persistenceInfoLabel;

    @FXML
    private Label moduleStatusLabel;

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

        welcomeHeadingLabel.setText("Halo, " + user.getFullName() + ".");
        roleBadgeLabel.setText("✓  " + user.getRole().name());
        nameInfoLabel.setText("Nama Lengkap: " + user.getFullName());
        emailInfoLabel.setText("Email: " + user.getEmail());
        preferenceInfoLabel.setText("Preferensi Aksesibilitas: " + user.getAccessibilityPreference().getLabel());
        persistenceInfoLabel.setText(session.isRememberSession()
                ? "✓  Sekali Login aktif: sesi tersimpan di perangkat ini."
                : "Sesi sementara: tidak disimpan setelah aplikasi ditutup.");
    }

    @FXML
    private void handleSelectMaps() {
        setActiveNav(navMapsButton, "Modul Peta Interaktif API Maps (OpenStreetMap + Leaflet + OSRM) akan dipasang pada Fase 3.");
    }

    @FXML
    private void handleSelectCatalog() {
        setActiveNav(navCatalogButton, "Modul Katalog Fasilitas & Filter Chip (Ramp, Lift, Toilet, Guiding Block) akan dipasang pada Fase 4.");
    }

    @FXML
    private void handleSelectPrefs() {
        setActiveNav(navPrefsButton, "Modul Preferensi Aksesibilitas & Izin Berbagi Titik Keberadaan akan dipasang pada Fase 4.");
    }

    @FXML
    private void handleSelectAdminFacilities() {
        setActiveNav(navAdminFacilitiesButton, "Modul Kelola Titik Peta Fasilitas & Coordinate Picker Admin akan dipasang pada Fase 5.");
    }

    @FXML
    private void handleSelectAdminReports() {
        setActiveNav(navAdminReportsButton, "Modul Laporan & Audit Lapangan khusus Admin akan dipasang pada Fase 5.");
    }

    private void setActiveNav(Button activeButton, String statusMessage) {
        List<Button> navButtons = List.of(
                navMapsButton, navCatalogButton, navPrefsButton,
                navAdminFacilitiesButton, navAdminReportsButton
        );
        for (Button button : navButtons) {
            if (button == null) {
                continue;
            }
            button.getStyleClass().removeAll("nav-item", "nav-item-active");
            button.getStyleClass().add(button == activeButton ? "nav-item-active" : "nav-item");
        }
        if (moduleStatusLabel != null) {
            moduleStatusLabel.setText(statusMessage);
        }
    }

    @FXML
    private void handleLogout() {
        AppContext.getInstance().getAuthService().logout();
        AppContext.getInstance().getNavigator().showLogin();
    }
}
