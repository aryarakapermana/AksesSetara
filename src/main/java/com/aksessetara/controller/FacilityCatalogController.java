package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.service.FacilityService;
import com.aksessetara.service.MapService;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Controller for 04-Facility-Catalog: responsive card grid, search, category/city/feature filters, and empty state.
 */
public class FacilityCatalogController {

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> categoryCombo;

    @FXML
    private ComboBox<String> cityCombo;

    @FXML
    private ToggleButton chipRamp;

    @FXML
    private ToggleButton chipLift;

    @FXML
    private ToggleButton chipToilet;

    @FXML
    private ToggleButton chipGuiding;

    @FXML
    private Label countLabel;

    @FXML
    private ScrollPane gridScroll;

    @FXML
    private FlowPane cardsFlowPane;

    @FXML
    private VBox emptyStateBox;

    @FXML
    private VBox loadingBox;

    @FXML
    private VBox errorStateBox;

    @FXML
    private Label errorStateMessage;

    private FacilityService facilityService;
    private MapService mapService;
    private MainShellController mainShellController;
    private List<Facility> allFacilities = List.of();

    @FXML
    private void initialize() {
        this.facilityService = AppContext.getInstance().getFacilityService();
        this.mapService = AppContext.getInstance().getMapService();

        List<String> cities = new ArrayList<>();
        cities.add("Semua kota");
        cities.addAll(MapService.CITY_PRESETS.keySet());
        cityCombo.setItems(FXCollections.observableArrayList(cities));
        cityCombo.getSelectionModel().selectFirst();

        loadData();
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

        facilityService.getPublishedFacilitiesAsync()
                .whenComplete((facilities, error) -> AsyncUiRunner.runOnUi(() -> {
                    setLoading(false);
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

        List<Facility> filtered = facilityService.filterAndSortByDistance(
                allFacilities,
                searchField.getText(),
                categoryCombo.getValue(),
                cityCombo.getValue(),
                requiredFeatures,
                mapService.getUserLatitude(),
                mapService.getUserLongitude()
        );

        countLabel.setText(filtered.size() + " fasilitas");
        renderCards(filtered);
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        categoryCombo.getSelectionModel().selectFirst();
        cityCombo.getSelectionModel().selectFirst();
        chipRamp.setSelected(false);
        chipLift.setSelected(false);
        chipToilet.setSelected(false);
        chipGuiding.setSelected(false);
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
        VBox card = new VBox(10.0);
        card.getStyleClass().addAll("card-surface", "card-interactive");
        card.setPrefWidth(308.0);
        card.setPadding(new Insets(18.0));
        card.setOnMouseClicked(e -> {
            if (mainShellController != null) {
                mainShellController.openFacilityDetail(facility);
            }
        });

        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                facility.getLatitude(), facility.getLongitude());

        HBox topRow = new HBox(8.0);
        Label catBadge = new Label(facility.getCategoryName() != null ? facility.getCategoryName() : "Fasilitas");
        catBadge.getStyleClass().add("badge-session");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label distLabel = new Label(DistanceCalculator.formatDistance(dist));
        distLabel.getStyleClass().add("caption-text");
        topRow.getChildren().addAll(catBadge, spacer, distLabel);

        Label titleLabel = new Label(facility.getFacilityName() != null ? facility.getFacilityName() : "Tanpa nama");
        titleLabel.getStyleClass().add("heading-md");
        titleLabel.setWrapText(true);

        Label cityLabel = new Label(facility.getCity() != null ? facility.getCity() : "");
        cityLabel.getStyleClass().add("caption-text");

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

        if (prioritized.isEmpty()) {
            Label noneChip = new Label("—  None");
            noneChip.getStyleClass().add("badge-unknown");
            badges.getChildren().add(noneChip);
        } else {
            int shown = 0;
            for (FacilityAccessibility item : prioritized) {
                if (shown >= 3) break;
                AvailabilityStatus status = item.getAvailability();
                String prefix = status == AvailabilityStatus.AVAILABLE ? "✓ " : "× ";
                Label chip = new Label(prefix + (item.getFeatureName() != null ? item.getFeatureName() : ""));
                chip.getStyleClass().add(status == AvailabilityStatus.AVAILABLE ? "badge-available" : "badge-unavailable");
                badges.getChildren().add(chip);
                shown++;
            }
        }

        Button detailBtn = new Button("Lihat detail  →");
        detailBtn.getStyleClass().add("link-action");
        detailBtn.setOnMouseClicked(javafx.scene.input.MouseEvent::consume);
        detailBtn.setOnAction(e -> {
            if (mainShellController != null) {
                mainShellController.openFacilityDetail(facility);
            }
        });

        card.getChildren().addAll(topRow, titleLabel, cityLabel, badges, detailBtn);
        return card;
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
