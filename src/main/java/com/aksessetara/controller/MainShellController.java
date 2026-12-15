package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.model.Facility;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.service.DisplayAccessibilityManager;
import com.aksessetara.service.ProfileAvatarService;
import com.aksessetara.util.AsyncUiRunner;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Main authenticated application shell hosting the 80px header, interactive account popover,
 * 236px Navy sidebar, and dynamic workspace.
 */
public class MainShellController {

    private static final String THEME_CSS = "/css/theme.css";

    @FXML private TextField globalSearchField;
    @FXML private Label sessionBadgeLabel;
    @FXML private Button profileMenuButton;
    @FXML private StackPane headerAvatarPane;
    @FXML private Label headerAvatarInitials;
    @FXML private ImageView headerAvatarImage;
    @FXML private Label profileChipLabel;
    @FXML private Label sidebarSectionLabel;
    @FXML private VBox adminNavGroup;
    @FXML private Button navMapsButton;
    @FXML private Button navCatalogButton;
    @FXML private Button navPrefsButton;
    @FXML private Button navAdminFacilitiesButton;
    @FXML private Button navAdminReportsButton;
    @FXML private StackPane contentArea;

    private ProfileAvatarService avatarService;
    private Popup accountPopup;
    private VBox popoverCard;
    private Label popoverAvatarInitials;
    private ImageView popoverAvatarImage;
    private Label popoverNameLabel;
    private Label popoverRoleBadge;
    private Label popoverEmailValue;
    private Label popoverDisabilityValue;
    private Label popoverStatusLabel;
    private Button popoverUploadBtn;
    private Button popoverRemoveBtn;

    private final PauseTransition hoverHideDelay = new PauseTransition(Duration.millis(240));
    private boolean popoverPinnedByClick;
    private boolean fileChooserOpen;

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        Optional<UserSession> sessionOpt = context.getAuthService().getCurrentSession();
        if (sessionOpt.isEmpty() || sessionOpt.get().getUser() == null) {
            context.getNavigator().showLogin();
            return;
        }

        this.avatarService = context.getProfileAvatarService();
        UserSession session = sessionOpt.get();
        User user = session.getUser();
        boolean isAdmin = user.isAdmin();

        String displayName = resolveDisplayName(user);
        profileChipLabel.setText(displayName);
        sidebarSectionLabel.setText(isAdmin ? "RUANG ADMIN" : "RUANG BERSAMA");
        adminNavGroup.setVisible(isAdmin);
        adminNavGroup.setManaged(isAdmin);

        sessionBadgeLabel.setText(session.isRememberSession()
                ? "✓  Sesi Aktif · Tidak perlu masuk ulang"
                : "✓  Sesi Sementara · Berlaku hingga aplikasi ditutup");

        applyCircularClip(headerAvatarImage, 16.0);
        buildAccountPopover();
        setupProfileHoverBehavior();
        refreshProfileHeaderAndAvatar(user);

        handleOpenMaps();
    }

    private void buildAccountPopover() {
        accountPopup = new Popup();
        accountPopup.setAutoHide(true);
        accountPopup.setHideOnEscape(true);
        accountPopup.setOnHidden(e -> popoverPinnedByClick = false);

        popoverCard = new VBox(12.0);
        popoverCard.getStyleClass().add("account-popover-card");
        popoverCard.setPrefWidth(324.0);
        popoverCard.setMaxWidth(340.0);
        popoverCard.setPadding(new Insets(18.0));

        // Header: 56px circular avatar + username + role badge
        HBox identityRow = new HBox(12.0);
        identityRow.setAlignment(Pos.CENTER_LEFT);

        StackPane bigAvatar = new StackPane();
        bigAvatar.setMinSize(56.0, 56.0);
        bigAvatar.setPrefSize(56.0, 56.0);
        bigAvatar.setMaxSize(56.0, 56.0);
        bigAvatar.getStyleClass().add("avatar-circle-lg");

        popoverAvatarInitials = new Label("AS");
        popoverAvatarInitials.getStyleClass().add("avatar-initials-lg");

        popoverAvatarImage = new ImageView();
        popoverAvatarImage.setFitWidth(56.0);
        popoverAvatarImage.setFitHeight(56.0);
        popoverAvatarImage.setPreserveRatio(false);
        popoverAvatarImage.setSmooth(true);
        popoverAvatarImage.setVisible(false);
        applyCircularClip(popoverAvatarImage, 28.0);

        bigAvatar.getChildren().addAll(popoverAvatarInitials, popoverAvatarImage);

        VBox nameCol = new VBox(4.0);
        HBox.setHgrow(nameCol, Priority.ALWAYS);
        popoverNameLabel = new Label("Pengguna");
        popoverNameLabel.getStyleClass().add("heading-md");
        popoverNameLabel.setWrapText(true);

        popoverRoleBadge = new Label("Pengguna");
        popoverRoleBadge.getStyleClass().add("badge-session");
        nameCol.getChildren().addAll(popoverNameLabel, popoverRoleBadge);

        identityRow.getChildren().addAll(bigAvatar, nameCol);

        // Account metadata box: Email & Disabilitas yang Diampu
        VBox infoBox = new VBox(8.0);
        infoBox.getStyleClass().add("card-cream-subtle");
        infoBox.setPadding(new Insets(12.0, 14.0, 12.0, 14.0));

        VBox emailRow = new VBox(2.0);
        Label emailTitle = new Label("Email");
        emailTitle.getStyleClass().add("caption-text");
        popoverEmailValue = new Label("-");
        popoverEmailValue.getStyleClass().add("field-label");
        popoverEmailValue.setWrapText(true);
        emailRow.getChildren().addAll(emailTitle, popoverEmailValue);

        VBox disabilityRow = new VBox(2.0);
        Label disabilityTitle = new Label("Disabilitas yang Diampu");
        disabilityTitle.getStyleClass().add("caption-text");
        popoverDisabilityValue = new Label("-");
        popoverDisabilityValue.getStyleClass().add("field-label");
        popoverDisabilityValue.setWrapText(true);
        disabilityRow.getChildren().addAll(disabilityTitle, popoverDisabilityValue);

        infoBox.getChildren().addAll(emailRow, disabilityRow);

        popoverStatusLabel = new Label();
        popoverStatusLabel.getStyleClass().add("caption-text");
        popoverStatusLabel.setWrapText(true);
        popoverStatusLabel.setVisible(false);
        popoverStatusLabel.setManaged(false);

        // Avatar upload & remove actions
        HBox avatarActions = new HBox(8.0);
        avatarActions.setAlignment(Pos.CENTER_LEFT);

        popoverUploadBtn = new Button("Unggah Foto Profil");
        popoverUploadBtn.getStyleClass().add("btn-primary");
        popoverUploadBtn.setMaxWidth(Double.MAX_VALUE);
        popoverUploadBtn.setAccessibleText("Unggah foto profil dari perangkat Anda");
        HBox.setHgrow(popoverUploadBtn, Priority.ALWAYS);
        popoverUploadBtn.setOnAction(e -> handleUploadProfilePhoto());

        popoverRemoveBtn = new Button("Hapus");
        popoverRemoveBtn.getStyleClass().add("btn-secondary");
        popoverRemoveBtn.setAccessibleText("Hapus foto profil saat ini");
        popoverRemoveBtn.setVisible(false);
        popoverRemoveBtn.setManaged(false);
        popoverRemoveBtn.setOnAction(e -> handleRemoveProfilePhoto());

        avatarActions.getChildren().addAll(popoverUploadBtn, popoverRemoveBtn);

        Button editPrefBtn = new Button("Ubah Profil Disabilitas & Tampilan");
        editPrefBtn.getStyleClass().add("btn-secondary");
        editPrefBtn.setMaxWidth(Double.MAX_VALUE);
        editPrefBtn.setAccessibleText("Buka halaman Preferensi Akses untuk mengubah profil disabilitas");
        editPrefBtn.setOnAction(e -> {
            hideAccountPopover();
            handleOpenPreferences();
        });

        popoverCard.getChildren().addAll(identityRow, infoBox, popoverStatusLabel, avatarActions, editPrefBtn);

        URL cssUrl = getClass().getResource(THEME_CSS);
        if (cssUrl != null) {
            popoverCard.getStylesheets().add(cssUrl.toExternalForm());
        }
        accountPopup.getContent().add(popoverCard);
    }

    private void setupProfileHoverBehavior() {
        hoverHideDelay.setOnFinished(e -> {
            if (!popoverPinnedByClick && !fileChooserOpen
                    && !profileMenuButton.isHover() && !popoverCard.isHover()) {
                accountPopup.hide();
            }
        });

        profileMenuButton.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> {
            hoverHideDelay.stop();
            if (!accountPopup.isShowing()) {
                showAccountPopover(false);
            }
        });
        profileMenuButton.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            if (!popoverPinnedByClick && !fileChooserOpen) {
                hoverHideDelay.playFromStart();
            }
        });
        popoverCard.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> hoverHideDelay.stop());
        popoverCard.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            if (!popoverPinnedByClick && !fileChooserOpen) {
                hoverHideDelay.playFromStart();
            }
        });
    }

    @FXML
    private void handleToggleProfilePopover() {
        hoverHideDelay.stop();
        if (accountPopup.isShowing() && popoverPinnedByClick) {
            hideAccountPopover();
        } else {
            showAccountPopover(true);
        }
    }

    private void showAccountPopover(boolean pinned) {
        Window owner = profileMenuButton.getScene() != null ? profileMenuButton.getScene().getWindow() : null;
        if (owner == null) {
            return;
        }
        Optional<UserSession> sessionOpt = AppContext.getInstance().getAuthService().getCurrentSession();
        if (sessionOpt.isEmpty() || sessionOpt.get().getUser() == null) {
            return;
        }

        this.popoverPinnedByClick = pinned;
        DisplayAccessibilityManager displayManager = AppContext.getInstance().getDisplayAccessibilityManager();
        displayManager.applyToRoot(popoverCard);
        refreshPopoverContent(sessionOpt.get().getUser());

        Bounds btnBounds = profileMenuButton.localToScreen(profileMenuButton.getBoundsInLocal());
        if (btnBounds == null) {
            return;
        }
        double popupWidth = 330.0;
        double desiredX = btnBounds.getMaxX() - popupWidth;
        double minX = owner.getX() + 12.0;
        double maxX = owner.getX() + owner.getWidth() - popupWidth - 12.0;
        double clampedX = Math.max(minX, Math.min(desiredX, maxX));
        double anchorY = btnBounds.getMaxY() + 6.0;

        if (!accountPopup.isShowing()) {
            accountPopup.show(owner, clampedX, anchorY);
        } else {
            accountPopup.setX(clampedX);
            accountPopup.setY(anchorY);
        }
    }

    private void hideAccountPopover() {
        hoverHideDelay.stop();
        popoverPinnedByClick = false;
        if (accountPopup != null && accountPopup.isShowing()) {
            accountPopup.hide();
        }
    }

    private void refreshPopoverContent(User user) {
        String displayName = resolveDisplayName(user);
        profileChipLabel.setText(displayName);
        popoverNameLabel.setText(displayName);
        popoverRoleBadge.setText(user.isAdmin() ? "Admin" : "Pengguna");
        popoverEmailValue.setText(user.getEmail() != null && !user.getEmail().isBlank() ? user.getEmail() : "-");

        AccessibilityPreference pref = user.getAccessibilityPreference() != null
                ? user.getAccessibilityPreference() : AccessibilityPreference.WHEELCHAIR;
        popoverDisabilityValue.setText(pref.getLabel());
        setPopoverStatus(null, false);
        refreshProfileHeaderAndAvatar(user);
    }

    private void refreshProfileHeaderAndAvatar(User user) {
        String initials = ProfileAvatarService.computeInitials(resolveDisplayName(user));
        headerAvatarInitials.setText(initials);
        if (popoverAvatarInitials != null) {
            popoverAvatarInitials.setText(initials);
        }

        Optional<Path> avatarPath = avatarService.getAvatarPath(user.getUserId());
        if (avatarPath.isPresent()) {
            Image img = new Image(avatarPath.get().toUri().toString(), 256, 256, true, true, false);
            if (!img.isError() && img.getWidth() > 0 && img.getHeight() > 0) {
                applyAvatarImage(headerAvatarImage, headerAvatarInitials, img);
                applyAvatarImage(popoverAvatarImage, popoverAvatarInitials, img);
                if (popoverRemoveBtn != null) {
                    popoverRemoveBtn.setVisible(true);
                    popoverRemoveBtn.setManaged(true);
                }
                return;
            }
        }
        clearAvatarImage(headerAvatarImage, headerAvatarInitials);
        clearAvatarImage(popoverAvatarImage, popoverAvatarInitials);
        if (popoverRemoveBtn != null) {
            popoverRemoveBtn.setVisible(false);
            popoverRemoveBtn.setManaged(false);
        }
    }

    private void handleUploadProfilePhoto() {
        Optional<UserSession> sessionOpt = AppContext.getInstance().getAuthService().getCurrentSession();
        if (sessionOpt.isEmpty() || sessionOpt.get().getUser() == null) {
            return;
        }
        User user = sessionOpt.get().getUser();
        Window owner = profileMenuButton.getScene() != null ? profileMenuButton.getScene().getWindow() : null;
        if (owner == null) {
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Pilih Foto Profil");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Gambar Profil (PNG, JPG, WEBP)", "*.png", "*.jpg", "*.jpeg", "*.webp")
        );

        fileChooserOpen = true;
        popoverPinnedByClick = true;
        File chosen;
        try {
            chosen = chooser.showOpenDialog(owner);
        } finally {
            fileChooserOpen = false;
        }
        if (chosen == null) {
            return;
        }

        popoverUploadBtn.setDisable(true);
        setPopoverStatus("Menyimpan foto profil…", false);
        avatarService.saveAvatarAsync(user.getUserId(), chosen.toPath())
                .whenComplete((savedPath, error) -> AsyncUiRunner.runOnUi(() -> {
                    popoverUploadBtn.setDisable(false);
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        setPopoverStatus("×  " + (cause.getMessage() != null ? cause.getMessage() : "Gagal mengunggah foto."), true);
                        return;
                    }
                    refreshProfileHeaderAndAvatar(user);
                    setPopoverStatus("✓  Foto profil berhasil diperbarui.", false);
                }));
    }

    private void handleRemoveProfilePhoto() {
        Optional<UserSession> sessionOpt = AppContext.getInstance().getAuthService().getCurrentSession();
        if (sessionOpt.isEmpty() || sessionOpt.get().getUser() == null) {
            return;
        }
        User user = sessionOpt.get().getUser();
        popoverRemoveBtn.setDisable(true);
        avatarService.removeAvatarAsync(user.getUserId())
                .whenComplete((v, error) -> AsyncUiRunner.runOnUi(() -> {
                    popoverRemoveBtn.setDisable(false);
                    refreshProfileHeaderAndAvatar(user);
                    setPopoverStatus("✓  Foto profil dihapus.", false);
                }));
    }

    private void setPopoverStatus(String message, boolean isError) {
        if (popoverStatusLabel == null) {
            return;
        }
        boolean visible = message != null && !message.isBlank();
        popoverStatusLabel.setVisible(visible);
        popoverStatusLabel.setManaged(visible);
        popoverStatusLabel.setText(visible ? message : "");
        popoverStatusLabel.getStyleClass().removeAll("caption-text", "error-banner-text");
        popoverStatusLabel.getStyleClass().add(isError ? "error-banner-text" : "caption-text");
    }

    private static void applyAvatarImage(ImageView view, Label initialsLabel, Image image) {
        if (view == null || image == null) {
            return;
        }
        // Center-square viewport prevents non-square photos from stretching inside circular avatar
        double side = Math.min(image.getWidth(), image.getHeight());
        double vx = (image.getWidth() - side) / 2.0;
        double vy = (image.getHeight() - side) / 2.0;
        view.setViewport(new Rectangle2D(vx, vy, side, side));
        view.setImage(image);
        view.setVisible(true);
        if (initialsLabel != null) {
            initialsLabel.setVisible(false);
        }
    }

    private static void clearAvatarImage(ImageView view, Label initialsLabel) {
        if (view != null) {
            view.setImage(null);
            view.setVisible(false);
        }
        if (initialsLabel != null) {
            initialsLabel.setVisible(true);
        }
    }

    private static void applyCircularClip(ImageView view, double radius) {
        if (view != null) {
            view.setClip(new Circle(radius, radius, radius));
        }
    }

    private static String resolveDisplayName(User user) {
        return user.getFullName() != null && !user.getFullName().isBlank()
                ? user.getFullName() : "Pengguna AksesSetara";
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
        hideAccountPopover();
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
