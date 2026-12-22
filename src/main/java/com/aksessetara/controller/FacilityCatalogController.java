package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.DataConfidence;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.service.BookmarkService;
import com.aksessetara.service.FacilityService;
import com.aksessetara.service.MapService;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;
import com.aksessetara.util.FeatureIconFactory;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Controller for 04-Facility-Catalog: keyboard-accessible card grid, 8-feature filters,
 * user accessibility preference matching, and offline fallback disclosure.
 */
public class FacilityCatalogController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private ComboBox<String> cityCombo;

    @FXML private ToggleButton chipMatchPreference;
    @FXML private ToggleButton chipRamp;
    @FXML private ToggleButton chipLift;
    @FXML private ToggleButton chipToilet;
    @FXML private ToggleButton chipGuiding;
    @FXML private ToggleButton chipBraille;
    @FXML private ToggleButton chipBisindo;
    @FXML private ToggleButton chipAudioLoop;
    @FXML private ToggleButton chipRuangSela;

    @FXML private HBox offlineBanner;
    @FXML private HBox profileMatchBanner;
    @FXML private Label profileMatchLabel;
    @FXML private Label countLabel;
    @FXML private ScrollPane gridScroll;
    @FXML private FlowPane cardsFlowPane;
    @FXML private VBox emptyStateBox;
    @FXML private VBox loadingBox;
    @FXML private VBox errorStateBox;
    @FXML private Label errorStateMessage;

    private FacilityService facilityService;
    private MapService mapService;
    private BookmarkService bookmarkService;
    private MainShellController mainShellController;
    private boolean isAdmin;
    private AccessibilityPreference userPreference = AccessibilityPreference.WHEELCHAIR;
    private List<Facility> allFacilities = List.of();
    private Set<Long> bookmarkedFacilityIds = Set.of();

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.facilityService = context.getFacilityService();
        this.mapService = context.getMapService();
        this.bookmarkService = context.getBookmarkService();
        Optional<User> currentUser = context.getAuthService().getCurrentSession().map(UserSession::getUser);
        this.isAdmin = currentUser.map(User::isAdmin).orElse(false);
        this.userPreference = currentUser
                .map(User::getAccessibilityPreference)
                .orElse(AccessibilityPreference.WHEELCHAIR);

        if (profileMatchBanner != null) {
            profileMatchBanner.setVisible(!isAdmin);
            profileMatchBanner.setManaged(!isAdmin);
        }
        if (chipMatchPreference != null) {
            chipMatchPreference.setVisible(!isAdmin);
            chipMatchPreference.setManaged(!isAdmin);
            if (isAdmin) {
                chipMatchPreference.setSelected(false);
            }
        }
        if (!isAdmin && profileMatchLabel != null) {
            profileMatchLabel.setText("★  Profil aktif: " + userPreference.getLabel()
                    + " · Prioritas: " + userPreference.getRecommendedFeatureSummary());
        }

        List<String> cities = new ArrayList<>();
        cities.add("Semua kota");
        cities.addAll(MapService.CITY_PRESETS.keySet());
        cityCombo.setItems(FXCollections.observableArrayList(cities));
        cityCombo.getSelectionModel().selectFirst();

        attachChipIcon(chipRamp, "RAMP");
        attachChipIcon(chipLift, "LIFT");
        attachChipIcon(chipToilet, "ACCESSIBLE_TOILET");
        attachChipIcon(chipGuiding, "GUIDING_BLOCK");
        attachChipIcon(chipBraille, "BRAILLE");
        attachChipIcon(chipBisindo, "BISINDO");
        attachChipIcon(chipAudioLoop, "AUDIO_LOOP");
        attachChipIcon(chipRuangSela, "RUANG_SELA");

        loadData();
    }

    private static void attachChipIcon(ToggleButton chip, String featureCode) {
        if (chip == null) {
            return;
        }
        chip.setGraphic(FeatureIconFactory.createInlineIcon(featureCode, chip.getText(), 13.0));
        chip.setGraphicTextGap(6.0);
    }

    public void setMainShellController(MainShellController mainShellController) {
        this.mainShellController = mainShellController;
    }

    public void applyInitialSearch(String query) {
        if (query != null) {
            searchField.setText(query);
            handleFilterChanged();
        }
    }

    @FXML
    private void handleRetryLoad() {
        loadData();
    }

    private void loadData() {
        showError(false, null);
        showEmpty(false);
        setLoading(true);
        facilityService.getCategoriesAsync()
                .whenComplete((categories, error) -> AsyncUiRunner.runOnUi(() -> {
                    List<String> names = new ArrayList<>();
                    names.add("Semua kategori");
                    if (error == null && categories != null) {
                        for (FacilityCategory c : categories) {
                            if (c.getCategoryName() != null && !c.getCategoryName().isBlank()) {
                                names.add(c.getCategoryName());
                            }
                        }
                    }
                    categoryCombo.setItems(FXCollections.observableArrayList(names));
                    categoryCombo.getSelectionModel().selectFirst();
                }));

        if (!isAdmin && bookmarkService != null) {
            bookmarkService.getMyBookmarkedFacilityIdsAsync()
                    .whenComplete((ids, err) -> AsyncUiRunner.runOnUi(() -> {
                        if (err == null && ids != null) {
                            this.bookmarkedFacilityIds = ids;
                            if (!allFacilities.isEmpty()) {
                                handleFilterChanged();
                            }
                        }
                    }));
        }

        facilityService.getPublishedFacilitiesAsync()
                .whenComplete((facilities, error) -> AsyncUiRunner.runOnUi(() -> {
                    setLoading(false);
                    boolean isOffline = facilityService.isUsingOfflineFallback();
                    if (offlineBanner != null) {
                        offlineBanner.setVisible(isOffline);
                        offlineBanner.setManaged(isOffline);
                    }
                    if (error != null || facilities == null) {
                        Throwable cause = error != null && error.getCause() != null ? error.getCause() : error;
                        String msg = cause != null && cause.getMessage() != null
                                ? cause.getMessage()
                                : "Periksa koneksi Anda lalu coba muat ulang.";
                        showError(true, msg);
                        return;
                    }
                    this.allFacilities = facilities;
                    handleFilterChanged();
                }));
    }

    @FXML
    private void handleFilterChanged() {
        Set<String> requiredFeatures = new HashSet<>();
        if (chipRamp.isSelected()) requiredFeatures.add("RAMP");
        if (chipLift.isSelected()) requiredFeatures.add("LIFT");
        if (chipToilet.isSelected()) requiredFeatures.add("ACCESSIBLE_TOILET");
        if (chipGuiding.isSelected()) requiredFeatures.add("GUIDING_BLOCK");
        if (chipBraille != null && chipBraille.isSelected()) requiredFeatures.add("BRAILLE");
        if (chipBisindo != null && chipBisindo.isSelected()) requiredFeatures.add("BISINDO");
        if (chipAudioLoop != null && chipAudioLoop.isSelected()) requiredFeatures.add("AUDIO_LOOP");
        if (chipRuangSela != null && chipRuangSela.isSelected()) requiredFeatures.add("RUANG_SELA");

        double uLat = mapService.getUserLatitude();
        double uLng = mapService.getUserLongitude();
        List<Facility> filtered = facilityService.filterAndSortByDistance(
                allFacilities,
                searchField.getText(),
                categoryCombo.getValue(),
                cityCombo.getValue(),
                requiredFeatures,
                uLat,
                uLng
        );

        if (!isAdmin && chipMatchPreference != null && chipMatchPreference.isSelected()) {
            filtered = filtered.stream()
                    .filter(f -> f.matchesPreference(userPreference))
                    .toList();
        } else if (!isAdmin && userPreference != AccessibilityPreference.COMPANION) {
            // Prioritize profile-matching facilities while preserving distance ordering within each group
            filtered = filtered.stream()
                    .sorted(Comparator
                            .comparing((Facility f) -> !f.matchesPreference(userPreference))
                            .thenComparingDouble(f -> DistanceCalculator.distanceMeters(
                                    uLat, uLng, f.getLatitude(), f.getLongitude())))
                    .toList();
        }

        countLabel.setText(filtered.size() + " fasilitas");
        renderCards(filtered);
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        categoryCombo.getSelectionModel().selectFirst();
        cityCombo.getSelectionModel().selectFirst();
        if (chipMatchPreference != null) chipMatchPreference.setSelected(false);
        chipRamp.setSelected(false);
        chipLift.setSelected(false);
        chipToilet.setSelected(false);
        chipGuiding.setSelected(false);
        if (chipBraille != null) chipBraille.setSelected(false);
        if (chipBisindo != null) chipBisindo.setSelected(false);
        if (chipAudioLoop != null) chipAudioLoop.setSelected(false);
        if (chipRuangSela != null) chipRuangSela.setSelected(false);
        handleFilterChanged();
    }

    private void renderCards(List<Facility> facilities) {
        cardsFlowPane.getChildren().clear();
        if (facilities.isEmpty()) {
            showEmpty(true);
            return;
        }
        showEmpty(false);

        for (Facility facility : facilities) {
            cardsFlowPane.getChildren().add(buildFacilityCard(facility));
        }
    }

    private VBox buildFacilityCard(Facility facility) {
        VBox content = new VBox(8.0);
        content.getStyleClass().addAll("card-surface", "card-interactive");
        content.setPrefWidth(308.0);
        content.setMinWidth(290.0);
        content.setMaxWidth(308.0);
        content.setMinHeight(Region.USE_PREF_SIZE);
        content.setMaxHeight(Region.USE_PREF_SIZE);
        content.setPadding(new Insets(16.0));
        content.setFocusTraversable(true);
        content.setAccessibleRole(AccessibleRole.BUTTON);

        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                facility.getLatitude(), facility.getLongitude());
        String distText = DistanceCalculator.formatDistance(dist);

        HBox topRow = new HBox(8.0);
        String catName = facility.getCategoryName() != null ? facility.getCategoryName() : "Fasilitas";
        Label catBadge = new Label(catName);
        catBadge.getStyleClass().add("badge-session");
        topRow.getChildren().add(catBadge);
        if (!isAdmin && bookmarkedFacilityIds.contains(facility.getFacilityId())) {
            Label favBadge = new Label("★ Favorit");
            favBadge.getStyleClass().addAll("badge-partial", "nearby-badge-mini");
            topRow.getChildren().add(favBadge);
        }
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label distLabel = new Label(distText);
        distLabel.getStyleClass().add("caption-text");
        topRow.getChildren().addAll(spacer, distLabel);

        String facName = facility.getFacilityName() != null ? facility.getFacilityName() : "Tanpa nama";
        Label titleLabel = new Label(facName);
        titleLabel.getStyleClass().add("heading-md");
        titleLabel.setWrapText(true);

        HBox metaRow = new HBox(8.0);
        String cityText = facility.getCity() != null ? facility.getCity() : "";
        Label cityLabel = new Label(cityText);
        cityLabel.getStyleClass().add("caption-text");
        Region metaSpacer = new Region();
        HBox.setHgrow(metaSpacer, Priority.ALWAYS);

        DataConfidence confidence = facility.resolveDataConfidence();
        Label confBadge = new Label(confidence.getBadgeText());
        confBadge.getStyleClass().addAll(
                confidence == DataConfidence.VERIFIED ? "badge-available"
                        : (confidence == DataConfidence.PARTIAL ? "badge-partial" : "badge-unknown"),
                "nearby-badge-mini"
        );
        metaRow.getChildren().addAll(cityLabel, metaSpacer, confBadge);

        FlowPane badges = new FlowPane(6.0, 6.0);
        List<FacilityAccessibility> prioritized = new ArrayList<>();
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            if (item.getAvailability() == AvailabilityStatus.AVAILABLE) {
                prioritized.add(item);
            }
        }
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            if (item.getAvailability() == AvailabilityStatus.UNAVAILABLE) {
                prioritized.add(item);
            }
        }

        List<String> a11yFeatureNames = new ArrayList<>();
        if (prioritized.isEmpty()) {
            Label unknownChip = new Label("?  Belum ada data");
            unknownChip.getStyleClass().add("badge-unknown");
            badges.getChildren().add(unknownChip);
        } else {
            int shown = 0;
            for (FacilityAccessibility item : prioritized) {
                if (shown >= 3) break;
                AvailabilityStatus status = item.getAvailability();
                String featName = item.getFeatureName() != null ? item.getFeatureName() : "";
                String prefix = status == AvailabilityStatus.AVAILABLE ? "✓ " : "× ";
                Label chip = new Label(prefix + featName);
                chip.setGraphic(FeatureIconFactory.createInlineIcon(item.getFeatureCode(), featName, 11.5));
                chip.setGraphicTextGap(5.0);
                chip.getStyleClass().add(status == AvailabilityStatus.AVAILABLE ? "badge-available" : "badge-unavailable");
                badges.getChildren().add(chip);
                a11yFeatureNames.add(featName + " " + status.getDisplayLabel());
                shown++;
            }
        }

        Label actionHint = new Label("Lihat detail fasilitas  →");
        actionHint.getStyleClass().add("link-action");

        content.getChildren().addAll(topRow, titleLabel, metaRow, badges, actionHint);

        String featuresSpoken = a11yFeatureNames.isEmpty()
                ? "Belum ada data fitur"
                : String.join(", ", a11yFeatureNames);
        content.setAccessibleText(facName + ", " + catName + ", " + cityText + ", jarak " + distText
                + ", status " + confidence.getDisplayLabel() + ", " + featuresSpoken
                + ". Tekan Enter untuk melihat detail.");
        content.setOnMouseClicked(e -> {
            if (mainShellController != null) {
                mainShellController.openFacilityDetail(facility);
            }
        });
        content.setOnKeyPressed(e -> {
            if ((e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) && mainShellController != null) {
                mainShellController.openFacilityDetail(facility);
                e.consume();
            }
        });
        return content;
    }

    private void showError(boolean visible, String message) {
        if (errorStateBox != null) {
            errorStateBox.setVisible(visible);
            errorStateBox.setManaged(visible);
        }
        if (errorStateMessage != null && message != null) {
            errorStateMessage.setText(message);
        }
        if (visible) {
            gridScroll.setVisible(false);
            gridScroll.setManaged(false);
            emptyStateBox.setVisible(false);
            emptyStateBox.setManaged(false);
        }
    }

    private void showEmpty(boolean empty) {
        emptyStateBox.setVisible(empty);
        emptyStateBox.setManaged(empty);
        gridScroll.setVisible(!empty);
        gridScroll.setManaged(!empty);
    }

    private void setLoading(boolean loading) {
        loadingBox.setVisible(loading);
        loadingBox.setManaged(loading);
        gridScroll.setVisible(!loading);
        gridScroll.setManaged(!loading);
    }
}
