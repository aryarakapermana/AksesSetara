package com.aksessetara.controller;

import com.aksessetara.config.AppConfig;
import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.service.FacilityService;
import com.aksessetara.service.MapService;
import com.aksessetara.util.AsyncUiRunner;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Controller for 06-Admin-Dashboard: manages KPIs, facilities, coordinates, categories, and features.
 */
public class AdminFacilitiesController {

    private static final int PAGE_SIZE = 5;

    @FXML private ToggleButton tabFacilitiesBtn;
    @FXML private ToggleButton tabCategoriesBtn;
    @FXML private ToggleButton tabFeaturesBtn;

    @FXML private Label kpiTotalLabel;
    @FXML private Label kpiPublishedLabel;
    @FXML private Label kpiPresenceLabel;
    @FXML private Label kpiCategoryLabel;

    @FXML private HBox facilitiesWorkspace;
    @FXML private VBox categoriesWorkspace;
    @FXML private VBox featuresWorkspace;

    @FXML private TextField adminSearchField;
    @FXML private Button sortButton;
    @FXML private TableView<Facility> facilityTable;
    @FXML private TableColumn<Facility, String> colName;
    @FXML private TableColumn<Facility, String> colCategory;
    @FXML private TableColumn<Facility, String> colStatus;
    @FXML private Label paginationInfoLabel;
    @FXML private Label pageNumberLabel;

    @FXML private Label formTitleLabel;
    @FXML private TextField nameInput;
    @FXML private ComboBox<FacilityCategory> categoryInput;
    @FXML private TextField cityInput;
    @FXML private TextField addressInput;
    @FXML private TextField phoneInput;
    @FXML private TextField latInput;
    @FXML private TextField lngInput;
    @FXML private VBox featureMatrixBox;
    @FXML private CheckBox publishCheckbox;
    @FXML private Label adminFormStatusLabel;

    @FXML private TextField newCategoryNameField;
    @FXML private TextField newCategoryDescField;
    @FXML private TableView<FacilityCategory> categoryTable;
    @FXML private TableColumn<FacilityCategory, String> colCatName;
    @FXML private TableColumn<FacilityCategory, String> colCatDesc;

    @FXML private TextField newFeatureCodeField;
    @FXML private TextField newFeatureNameField;
    @FXML private TextField newFeatureDescField;
    @FXML private TableView<AccessibilityFeature> featureTable;
    @FXML private TableColumn<AccessibilityFeature, String> colFeatCode;
    @FXML private TableColumn<AccessibilityFeature, String> colFeatName;
    @FXML private TableColumn<AccessibilityFeature, String> colFeatDesc;

    private FacilityService facilityService;
    private MapService mapService;
    private List<Facility> allFacilities = List.of();
    private List<Facility> filteredFacilities = List.of();
    private List<AccessibilityFeature> masterFeatures = List.of();
    private final Map<Long, ComboBox<AvailabilityStatus>> featureStatusSelectors = new HashMap<>();

    private Facility editingFacility;
    private boolean sortAscending = true;
    private int currentPage = 0;

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.facilityService = context.getFacilityService();
        this.mapService = context.getMapService();

        colName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getFacilityName()));
        colCategory.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCategoryName()));
        colStatus.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getPublicationStatus() == PublicationStatus.PUBLISHED ? "✓ Published" : "? Draft"));

        colCatName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCategoryName()));
        colCatDesc.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDescription()));

        colFeatCode.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getFeatureCode()));
        colFeatName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getFeatureName()));
        colFeatDesc.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDescription()));

        facilityTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            }
        });

        reloadAll();
    }

    private void reloadAll() {
        facilityService.getCategoriesAsync().thenAccept(cats -> AsyncUiRunner.runOnUi(() -> {
            categoryInput.setItems(FXCollections.observableArrayList(cats));
            if (!cats.isEmpty() && categoryInput.getValue() == null) {
                categoryInput.getSelectionModel().selectFirst();
            }
            categoryTable.setItems(FXCollections.observableArrayList(cats));
            kpiCategoryLabel.setText(String.valueOf(cats.size()));
        }));

        facilityService.getFeaturesAsync().thenAccept(feats -> AsyncUiRunner.runOnUi(() -> {
            this.masterFeatures = feats;
            featureTable.setItems(FXCollections.observableArrayList(feats));
            rebuildFeatureMatrix();
        }));

        mapService.loadMapSnapshotAsync(null).thenAccept(snapshot -> AsyncUiRunner.runOnUi(() ->
                kpiPresenceLabel.setText(String.valueOf(snapshot.presencePoints().size()))));

        facilityService.getAllFacilitiesAdminAsync().thenAccept(list -> AsyncUiRunner.runOnUi(() -> {
            this.allFacilities = list;
            kpiTotalLabel.setText(String.valueOf(list.size()));
            long publishedCount = list.stream()
                    .filter(f -> f.getPublicationStatus() == PublicationStatus.PUBLISHED)
                    .count();
            kpiPublishedLabel.setText(String.valueOf(publishedCount));
            handleFilterFacilities();
        }));
    }

    private void rebuildFeatureMatrix() {
        featureMatrixBox.getChildren().clear();
        featureStatusSelectors.clear();
        for (AccessibilityFeature feat : masterFeatures) {
            HBox row = new HBox(8.0);
            Label label = new Label(feat.getFeatureName());
            label.getStyleClass().add("caption-text");
            label.setPrefWidth(135.0);

            ComboBox<AvailabilityStatus> combo = new ComboBox<>(
                    FXCollections.observableArrayList(AvailabilityStatus.values()));
            combo.getSelectionModel().select(AvailabilityStatus.UNKNOWN);
            combo.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(combo, Priority.ALWAYS);

            featureStatusSelectors.put(feat.getFeatureId(), combo);
            row.getChildren().addAll(label, combo);
            featureMatrixBox.getChildren().add(row);
        }
    }

    @FXML
    private void handleSwitchSubTab() {
        boolean showFac = tabFacilitiesBtn.isSelected();
        boolean showCat = tabCategoriesBtn.isSelected();
        boolean showFeat = tabFeaturesBtn.isSelected();

        if (!showFac && !showCat && !showFeat) {
            tabFacilitiesBtn.setSelected(true);
            showFac = true;
        }
        facilitiesWorkspace.setVisible(showFac);
        facilitiesWorkspace.setManaged(showFac);
        categoriesWorkspace.setVisible(showCat);
        categoriesWorkspace.setManaged(showCat);
        featuresWorkspace.setVisible(showFeat);
        featuresWorkspace.setManaged(showFeat);
    }

    @FXML
    private void handleFilterFacilities() {
        String q = adminSearchField.getText() != null
                ? adminSearchField.getText().trim().toLowerCase(Locale.ROOT)
                : "";
        Comparator<Facility> cmp = Comparator.comparing(
                f -> f.getFacilityName() != null ? f.getFacilityName().toLowerCase(Locale.ROOT) : "");
        if (!sortAscending) {
            cmp = cmp.reversed();
        }
        this.filteredFacilities = allFacilities.stream()
                .filter(f -> q.isEmpty()
                        || (f.getFacilityName() != null && f.getFacilityName().toLowerCase(Locale.ROOT).contains(q)))
                .sorted(cmp)
                .toList();
        this.currentPage = 0;
        renderPage();
    }

    @FXML
    private void handleToggleSort() {
        sortAscending = !sortAscending;
        sortButton.setText(sortAscending ? "Urutkan: Nama  ↓" : "Urutkan: Nama  ↑");
        handleFilterFacilities();
    }

    @FXML
    private void handlePrevPage() {
        if (currentPage > 0) {
            currentPage--;
            renderPage();
        }
    }

    @FXML
    private void handleNextPage() {
        int maxPage = Math.max(0, (filteredFacilities.size() - 1) / PAGE_SIZE);
        if (currentPage < maxPage) {
            currentPage++;
            renderPage();
        }
    }

    private void renderPage() {
        int total = filteredFacilities.size();
        int from = total == 0 ? 0 : currentPage * PAGE_SIZE;
        int to = Math.min(total, from + PAGE_SIZE);
        facilityTable.setItems(FXCollections.observableArrayList(filteredFacilities.subList(from, to)));
        paginationInfoLabel.setText(total == 0 ? "0 fasilitas" : (from + 1) + "–" + to + " dari " + total + " fasilitas");
        pageNumberLabel.setText(String.valueOf(currentPage + 1));
    }

    @FXML
    private void handleEditSelectedFacility() {
        Facility selected = facilityTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            populateForm(selected);
        }
    }

    @FXML
    private void handleDeleteSelectedFacility() {
        Facility selected = facilityTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        facilityService.deleteFacilityAsync(selected.getFacilityId())
                .thenRun(() -> AsyncUiRunner.runOnUi(() -> {
                    adminFormStatusLabel.setText("✓  Fasilitas dihapus.");
                    handleResetForm();
                    reloadAll();
                }));
    }

    private void populateForm(Facility facility) {
        this.editingFacility = facility;
        formTitleLabel.setText("Edit Titik Peta");
        nameInput.setText(facility.getFacilityName());
        cityInput.setText(facility.getCity());
        addressInput.setText(facility.getAddress());
        phoneInput.setText(facility.getPhone());
        latInput.setText(String.format(Locale.US, "%.4f", facility.getLatitude()));
        lngInput.setText(String.format(Locale.US, "%.4f", facility.getLongitude()));
        publishCheckbox.setSelected(facility.getPublicationStatus() == PublicationStatus.PUBLISHED);

        for (FacilityCategory cat : categoryInput.getItems()) {
            if (cat.getCategoryId() == facility.getCategoryId()) {
                categoryInput.getSelectionModel().select(cat);
                break;
            }
        }
        for (AccessibilityFeature feat : masterFeatures) {
            ComboBox<AvailabilityStatus> combo = featureStatusSelectors.get(feat.getFeatureId());
            if (combo == null) continue;
            AvailabilityStatus status = facility.getAccessibilityItems().stream()
                    .filter(item -> item.getFeatureId() == feat.getFeatureId())
                    .map(FacilityAccessibility::getAvailability)
                    .findFirst()
                    .orElse(AvailabilityStatus.UNKNOWN);
            combo.getSelectionModel().select(status);
        }
    }

    @FXML
    private void handleResetForm() {
        this.editingFacility = null;
        formTitleLabel.setText("Tambah / Edit Titik Peta");
        nameInput.clear();
        cityInput.setText(AppConfig.DEFAULT_CITY);
        addressInput.clear();
        phoneInput.clear();
        latInput.setText(String.format(Locale.US, "%.4f", AppConfig.DEFAULT_LATITUDE));
        lngInput.setText(String.format(Locale.US, "%.4f", AppConfig.DEFAULT_LONGITUDE));
        publishCheckbox.setSelected(true);
        for (ComboBox<AvailabilityStatus> combo : featureStatusSelectors.values()) {
            combo.getSelectionModel().select(AvailabilityStatus.UNKNOWN);
        }
    }

    @FXML
    private void handleSaveFacility() {
        double lat;
        double lng;
        try {
            lat = Double.parseDouble(latInput.getText().trim());
            lng = Double.parseDouble(lngInput.getText().trim());
        } catch (NumberFormatException e) {
            adminFormStatusLabel.setText("×  Latitude dan Longitude harus berupa angka desimal.");
            return;
        }

        Facility facility = editingFacility != null ? editingFacility : new Facility();
        facility.setFacilityName(nameInput.getText());
        FacilityCategory cat = categoryInput.getValue();
        if (cat != null) {
            facility.setCategoryId(cat.getCategoryId());
            facility.setCategoryName(cat.getCategoryName());
        }
        facility.setCity(cityInput.getText());
        facility.setAddress(addressInput.getText());
        facility.setPhone(phoneInput.getText());
        facility.setLatitude(lat);
        facility.setLongitude(lng);
        facility.setPublicationStatus(publishCheckbox.isSelected() ? PublicationStatus.PUBLISHED : PublicationStatus.PENDING);

        List<FacilityAccessibility> items = new ArrayList<>();
        for (AccessibilityFeature feat : masterFeatures) {
            ComboBox<AvailabilityStatus> combo = featureStatusSelectors.get(feat.getFeatureId());
            AvailabilityStatus status = combo != null ? combo.getValue() : AvailabilityStatus.UNKNOWN;
            items.add(new FacilityAccessibility(
                    facility.getFacilityId(), feat.getFeatureId(), feat.getFeatureCode(), feat.getFeatureName(), status, ""));
        }
        facility.setAccessibilityItems(items);

        facilityService.saveFacilityAsync(facility).whenComplete((saved, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err != null) {
                adminFormStatusLabel.setText("×  " + err.getMessage());
                return;
            }
            adminFormStatusLabel.setText("✓  Titik fasilitas berhasil disimpan.");
            handleResetForm();
            reloadAll();
        }));
    }

    @FXML
    private void handleOpenCoordinatePicker() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Pilih Koordinat Fasilitas pada Peta");

        Canvas canvas = new Canvas(560, 380);
        Label coordPreview = new Label("Klik titik di peta untuk memilih Latitude & Longitude.");
        coordPreview.setStyle("-fx-text-fill: #00105B; -fx-font-weight: bold;");

        double baseLat = AppConfig.DEFAULT_LATITUDE;
        double baseLng = AppConfig.DEFAULT_LONGITUDE;
        double scale = 11500.0;

        drawPickerCanvas(canvas, baseLat, baseLng);

        final double[] chosen = {baseLat, baseLng};
        canvas.setOnMouseClicked(e -> {
            chosen[0] = baseLat - (e.getY() - 190.0) / scale;
            chosen[1] = baseLng + (e.getX() - 280.0) / scale;
            drawPickerCanvas(canvas, chosen[0], chosen[1]);
            GraphicsContext gc = canvas.getGraphicsContext2D();
            gc.setFill(Color.web("#00105B"));
            gc.fillOval(e.getX() - 10, e.getY() - 10, 20, 20);
            coordPreview.setText(String.format(Locale.US, "Terpilih: %.4f, %.4f", chosen[0], chosen[1]));
        });

        Button applyBtn = new Button("Gunakan Koordinat Ini");
        applyBtn.getStyleClass().add("btn-primary");
        applyBtn.setOnAction(e -> {
            latInput.setText(String.format(Locale.US, "%.4f", chosen[0]));
            lngInput.setText(String.format(Locale.US, "%.4f", chosen[1]));
            dialog.close();
        });

        VBox root = new VBox(12, coordPreview, canvas, applyBtn);
        root.setPadding(new Insets(16));
        root.setStyle("-fx-background-color: #FCF9EC;");
        Scene scene = new Scene(root);
        if (getClass().getResource("/css/theme.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        }
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void drawPickerCanvas(Canvas canvas, double lat, double lng) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#EFEAD8"));
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.setFill(Color.web("#E3DEC9"));
        for (double x = 20; x < canvas.getWidth(); x += 80) {
            for (double y = 20; y < canvas.getHeight(); y += 70) {
                gc.fillRoundRect(x, y, 56, 48, 8, 8);
            }
        }
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(10);
        gc.strokeLine(canvas.getWidth() * 0.35, 0, canvas.getWidth() * 0.45, canvas.getHeight());
        gc.strokeLine(0, canvas.getHeight() * 0.55, canvas.getWidth(), canvas.getHeight() * 0.48);
    }

    @FXML
    private void handleSaveCategory() {
        FacilityCategory cat = new FacilityCategory(0, newCategoryNameField.getText(), newCategoryDescField.getText());
        facilityService.saveCategoryAsync(cat).whenComplete((saved, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err == null) {
                newCategoryNameField.clear();
                newCategoryDescField.clear();
                reloadAll();
            }
        }));
    }

    @FXML
    private void handleDeleteCategory() {
        FacilityCategory selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            facilityService.deleteCategoryAsync(selected.getCategoryId())
                    .thenRun(() -> AsyncUiRunner.runOnUi(this::reloadAll));
        }
    }

    @FXML
    private void handleSaveFeature() {
        AccessibilityFeature feat = new AccessibilityFeature(
                0, newFeatureCodeField.getText(), newFeatureNameField.getText(), newFeatureDescField.getText());
        facilityService.saveFeatureAsync(feat).whenComplete((saved, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err == null) {
                newFeatureCodeField.clear();
                newFeatureNameField.clear();
                newFeatureDescField.clear();
                reloadAll();
            }
        }));
    }

    @FXML
    private void handleDeleteFeature() {
        AccessibilityFeature selected = featureTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            facilityService.deleteFeatureAsync(selected.getFeatureId())
                    .thenRun(() -> AsyncUiRunner.runOnUi(this::reloadAll));
        }
    }
}
