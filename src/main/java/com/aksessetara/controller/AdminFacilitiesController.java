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
import com.aksessetara.util.FeatureIconFactory;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Controller for 06-Admin-Dashboard: manages KPIs, facilities, coordinates, categories, and features.
 */
public class AdminFacilitiesController {

    private static final int PAGE_SIZE = 15;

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
    @FXML private ComboBox<String> adminStatusFilterCombo;
    @FXML private Button sortButton;
    @FXML private TableView<Facility> facilityTable;
    @FXML private TableColumn<Facility, String> colName;
    @FXML private TableColumn<Facility, String> colCategory;
    @FXML private TableColumn<Facility, String> colCity;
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
    @FXML private Button saveFacilityBtn;

    @FXML private TextField newCategoryNameField;
    @FXML private TextField newCategoryDescField;
    @FXML private Label categoryStatusLabel;
    @FXML private TableView<FacilityCategory> categoryTable;
    @FXML private TableColumn<FacilityCategory, String> colCatName;
    @FXML private TableColumn<FacilityCategory, String> colCatDesc;

    @FXML private TextField newFeatureCodeField;
    @FXML private TextField newFeatureNameField;
    @FXML private TextField newFeatureDescField;
    @FXML private Label featureStatusLabel;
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

        colName.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getFacilityName())));
        colCategory.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getCategoryName())));
        colCity.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getCity())));
        colStatus.setCellValueFactory(data -> new SimpleStringProperty(formatPublicationStatus(data.getValue().getPublicationStatus())));

        facilityTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        categoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        featureTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        adminStatusFilterCombo.setItems(FXCollections.observableArrayList(
                "Semua status", "Dipublikasikan", "Draf", "Diarsipkan"));
        adminStatusFilterCombo.getSelectionModel().selectFirst();

        colCatName.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getCategoryName())));
        colCatDesc.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getDescription())));

        colFeatCode.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getFeatureCode())));
        colFeatName.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getFeatureName())));
        colFeatDesc.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().getDescription())));

        facilityTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            }
        });

        reloadAll();
    }

    private static String safe(String value) {
        return value != null ? value : "";
    }

    private static String rootMessage(Throwable err) {
        if (err == null) {
            return "Terjadi kesalahan.";
        }
        Throwable cause = err.getCause() != null ? err.getCause() : err;
        return cause.getMessage() != null && !cause.getMessage().isBlank()
                ? cause.getMessage()
                : cause.getClass().getSimpleName();
    }

    private static String formatPublicationStatus(PublicationStatus status) {
        if (status == PublicationStatus.PUBLISHED) {
            return "✓ Dipublikasikan";
        }
        if (status == PublicationStatus.ARCHIVED) {
            return "× Diarsipkan";
        }
        return "? Draf";
    }

    private void reloadAll() {
        facilityService.getCategoriesAsync().whenComplete((cats, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err != null || cats == null) {
                if (categoryStatusLabel != null) {
                    categoryStatusLabel.setText("×  Gagal memuat kategori: " + rootMessage(err));
                }
                return;
            }
            categoryInput.setItems(FXCollections.observableArrayList(cats));
            if (!cats.isEmpty() && categoryInput.getValue() == null) {
                categoryInput.getSelectionModel().selectFirst();
            }
            categoryTable.setItems(FXCollections.observableArrayList(cats));
            kpiCategoryLabel.setText(String.valueOf(cats.size()));
        }));

        facilityService.getFeaturesAsync().whenComplete((feats, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err != null || feats == null) {
                if (featureStatusLabel != null) {
                    featureStatusLabel.setText("×  Gagal memuat fitur: " + rootMessage(err));
                }
                return;
            }
            this.masterFeatures = feats;
            featureTable.setItems(FXCollections.observableArrayList(feats));
            rebuildFeatureMatrix();
        }));

        mapService.loadMapSnapshotAsync(null).whenComplete((snapshot, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err == null && snapshot != null) {
                kpiPresenceLabel.setText(String.valueOf(snapshot.presencePoints().size()));
            }
        }));

        facilityService.getAllFacilitiesAdminAsync().whenComplete((list, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err != null || list == null) {
                adminFormStatusLabel.setText("×  Gagal memuat daftar fasilitas: " + rootMessage(err));
                return;
            }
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
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            javafx.scene.layout.StackPane iconBadge = FeatureIconFactory.createBadgeIcon(
                    feat.getFeatureCode(), feat.getFeatureName());
            Label label = new Label(feat.getFeatureName());
            label.getStyleClass().add("caption-text");
            label.setPrefWidth(122.0);

            ComboBox<AvailabilityStatus> combo = new ComboBox<>(
                    FXCollections.observableArrayList(AvailabilityStatus.values()));
            combo.getSelectionModel().select(AvailabilityStatus.UNKNOWN);
            combo.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(combo, Priority.ALWAYS);

            featureStatusSelectors.put(feat.getFeatureId(), combo);
            row.getChildren().addAll(iconBadge, label, combo);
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
        String statusFilter = adminStatusFilterCombo != null ? adminStatusFilterCombo.getValue() : "Semua status";
        Comparator<Facility> cmp = Comparator.comparing(
                f -> f.getFacilityName() != null ? f.getFacilityName().toLowerCase(Locale.ROOT) : "");
        if (!sortAscending) {
            cmp = cmp.reversed();
        }
        this.filteredFacilities = allFacilities.stream()
                .filter(f -> q.isEmpty()
                        || (f.getFacilityName() != null && f.getFacilityName().toLowerCase(Locale.ROOT).contains(q))
                        || (f.getCity() != null && f.getCity().toLowerCase(Locale.ROOT).contains(q)))
                .filter(f -> matchesStatusFilter(f.getPublicationStatus(), statusFilter))
                .sorted(cmp)
                .toList();
        this.currentPage = 0;
        renderPage();
    }

    private static boolean matchesStatusFilter(PublicationStatus status, String filter) {
        if (filter == null || "Semua status".equals(filter)) {
            return true;
        }
        if ("Dipublikasikan".equals(filter)) {
            return status == PublicationStatus.PUBLISHED;
        }
        if ("Diarsipkan".equals(filter)) {
            return status == PublicationStatus.ARCHIVED;
        }
        return status == PublicationStatus.PENDING || status == null;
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
        int totalPages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        int from = total == 0 ? 0 : currentPage * PAGE_SIZE;
        int to = Math.min(total, from + PAGE_SIZE);
        facilityTable.setItems(FXCollections.observableArrayList(filteredFacilities.subList(from, to)));
        paginationInfoLabel.setText(total == 0 ? "0 fasilitas" : (from + 1) + "–" + to + " dari " + total + " fasilitas");
        pageNumberLabel.setText((currentPage + 1) + " / " + totalPages);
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
            adminFormStatusLabel.setText("×  Pilih fasilitas di tabel terlebih dahulu untuk dihapus.");
            return;
        }
        if (!confirmDeletion("Hapus Fasilitas",
                "Yakin ingin menghapus fasilitas \"" + safe(selected.getFacilityName())
                        + "\" beserta checklist aksesibilitasnya? Tindakan ini tidak dapat dibatalkan.")) {
            return;
        }
        facilityService.deleteFacilityAsync(selected.getFacilityId())
                .whenComplete((v, err) -> AsyncUiRunner.runOnUi(() -> {
                    if (err != null) {
                        adminFormStatusLabel.setText("×  Gagal menghapus fasilitas: " + rootMessage(err));
                        return;
                    }
                    adminFormStatusLabel.setText("✓  Fasilitas berhasil dihapus.");
                    handleResetForm();
                    reloadAll();
                }));
    }

    private void populateForm(Facility facility) {
        this.editingFacility = facility;
        formTitleLabel.setText("Ubah Titik Peta");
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
        formTitleLabel.setText("Tambah / Ubah Titik Peta");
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
            adminFormStatusLabel.setText("×  Garis Lintang dan Garis Bujur harus berupa angka desimal.");
            return;
        }
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            adminFormStatusLabel.setText("×  Koordinat di luar batas valid (Lintang -90..90, Bujur -180..180).");
            return;
        }

        FacilityCategory cat = categoryInput.getValue();
        if (cat == null) {
            adminFormStatusLabel.setText("×  Kategori fasilitas wajib dipilih.");
            return;
        }

        // Build a fresh payload so failed saves never mutate the TableView row in place
        Facility facility = new Facility();
        Map<Long, String> existingNotesByFeatureId = new HashMap<>();
        if (editingFacility != null) {
            facility.setFacilityId(editingFacility.getFacilityId());
            facility.setDescription(editingFacility.getDescription());
            facility.setCreatedAt(editingFacility.getCreatedAt());
            facility.setCoordinateAccuracy(editingFacility.getCoordinateAccuracy());
            facility.setLastVerifiedAt(editingFacility.getLastVerifiedAt());
            for (FacilityAccessibility existingItem : editingFacility.getAccessibilityItems()) {
                existingNotesByFeatureId.put(existingItem.getFeatureId(),
                        existingItem.getNotes() != null ? existingItem.getNotes() : "");
            }
        }
        facility.setFacilityName(nameInput.getText());
        facility.setCategoryId(cat.getCategoryId());
        facility.setCategoryName(cat.getCategoryName());
        facility.setCity(cityInput.getText());
        facility.setAddress(addressInput.getText());
        facility.setPhone(phoneInput.getText());
        facility.setLatitude(lat);
        facility.setLongitude(lng);
        PublicationStatus targetStatus = publishCheckbox.isSelected()
                ? PublicationStatus.PUBLISHED : PublicationStatus.PENDING;
        facility.setPublicationStatus(targetStatus);
        if (targetStatus == PublicationStatus.PUBLISHED) {
            facility.setLastVerifiedAt(Instant.now().toString());
        }

        List<FacilityAccessibility> items = new ArrayList<>();
        for (AccessibilityFeature feat : masterFeatures) {
            ComboBox<AvailabilityStatus> combo = featureStatusSelectors.get(feat.getFeatureId());
            AvailabilityStatus status = combo != null && combo.getValue() != null
                    ? combo.getValue() : AvailabilityStatus.UNKNOWN;
            String preservedNote = existingNotesByFeatureId.getOrDefault(feat.getFeatureId(), "");
            items.add(new FacilityAccessibility(
                    facility.getFacilityId(), feat.getFeatureId(), feat.getFeatureCode(), feat.getFeatureName(),
                    status, preservedNote));
        }
        facility.setAccessibilityItems(items);

        if (saveFacilityBtn != null) {
            saveFacilityBtn.setDisable(true);
        }
        facilityService.saveFacilityAsync(facility).whenComplete((saved, err) -> AsyncUiRunner.runOnUi(() -> {
            if (saveFacilityBtn != null) {
                saveFacilityBtn.setDisable(false);
            }
            if (err != null) {
                adminFormStatusLabel.setText("×  " + rootMessage(err));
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
        Label coordPreview = new Label("Klik titik di peta untuk memilih Garis Lintang & Garis Bujur.");
        coordPreview.getStyleClass().add("field-label");

        double baseLat = AppConfig.DEFAULT_LATITUDE;
        double baseLng = AppConfig.DEFAULT_LONGITUDE;
        try {
            double parsedLat = Double.parseDouble(latInput.getText().trim());
            double parsedLng = Double.parseDouble(lngInput.getText().trim());
            if (parsedLat >= -90.0 && parsedLat <= 90.0 && parsedLng >= -180.0 && parsedLng <= 180.0) {
                baseLat = parsedLat;
                baseLng = parsedLng;
            }
        } catch (NumberFormatException ignored) {
            // Keep Jakarta Pusat defaults when inputs are blank or invalid
        }
        double scale = 11500.0;

        drawPickerCanvas(canvas, baseLat, baseLng);

        final double centerLat = baseLat;
        final double centerLng = baseLng;
        final double[] chosen = {baseLat, baseLng};
        canvas.setOnMouseClicked(e -> {
            chosen[0] = centerLat - (e.getY() - 190.0) / scale;
            chosen[1] = centerLng + (e.getX() - 280.0) / scale;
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
        root.getStyleClass().add("page-cream");
        Scene scene = new Scene(root);
        if (getClass().getResource("/css/theme.css") != null) {
            scene.getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        }
        AppContext.getInstance().getDisplayAccessibilityManager().applyToScene(scene);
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
            if (err != null) {
                if (categoryStatusLabel != null) {
                    categoryStatusLabel.setText("×  " + rootMessage(err));
                }
                return;
            }
            newCategoryNameField.clear();
            newCategoryDescField.clear();
            if (categoryStatusLabel != null) {
                categoryStatusLabel.setText("✓  Kategori berhasil ditambahkan.");
            }
            reloadAll();
        }));
    }

    @FXML
    private void handleDeleteCategory() {
        FacilityCategory selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            if (categoryStatusLabel != null) {
                categoryStatusLabel.setText("×  Pilih kategori yang ingin dihapus terlebih dahulu.");
            }
            return;
        }
        if (!confirmDeletion("Hapus Kategori",
                "Yakin ingin menghapus kategori \"" + safe(selected.getCategoryName()) + "\"?")) {
            return;
        }
        facilityService.deleteCategoryAsync(selected.getCategoryId())
                .whenComplete((v, err) -> AsyncUiRunner.runOnUi(() -> {
                    if (err != null) {
                        if (categoryStatusLabel != null) {
                            categoryStatusLabel.setText("×  Gagal menghapus kategori: " + rootMessage(err));
                        }
                        return;
                    }
                    if (categoryStatusLabel != null) {
                        categoryStatusLabel.setText("✓  Kategori berhasil dihapus.");
                    }
                    reloadAll();
                }));
    }

    @FXML
    private void handleSaveFeature() {
        AccessibilityFeature feat = new AccessibilityFeature(
                0, newFeatureCodeField.getText(), newFeatureNameField.getText(), newFeatureDescField.getText());
        facilityService.saveFeatureAsync(feat).whenComplete((saved, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err != null) {
                if (featureStatusLabel != null) {
                    featureStatusLabel.setText("×  " + rootMessage(err));
                }
                return;
            }
            newFeatureCodeField.clear();
            newFeatureNameField.clear();
            newFeatureDescField.clear();
            if (featureStatusLabel != null) {
                featureStatusLabel.setText("✓  Fitur aksesibilitas berhasil ditambahkan.");
            }
            reloadAll();
        }));
    }

    @FXML
    private void handleDeleteFeature() {
        AccessibilityFeature selected = featureTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            if (featureStatusLabel != null) {
                featureStatusLabel.setText("×  Pilih fitur aksesibilitas yang ingin dihapus terlebih dahulu.");
            }
            return;
        }
        if (!confirmDeletion("Hapus Fitur Aksesibilitas",
                "Yakin ingin menghapus fitur \"" + safe(selected.getFeatureName()) + "\" dari master data?")) {
            return;
        }
        facilityService.deleteFeatureAsync(selected.getFeatureId())
                .whenComplete((v, err) -> AsyncUiRunner.runOnUi(() -> {
                    if (err != null) {
                        if (featureStatusLabel != null) {
                            featureStatusLabel.setText("×  Gagal menghapus fitur: " + rootMessage(err));
                        }
                        return;
                    }
                    if (featureStatusLabel != null) {
                        featureStatusLabel.setText("✓  Fitur aksesibilitas berhasil dihapus.");
                    }
                    reloadAll();
                }));
    }

    private boolean confirmDeletion(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        ButtonType deleteBtn = new ButtonType("Hapus", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType("Batal", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(deleteBtn, cancelBtn);
        if (facilityTable != null && facilityTable.getScene() != null) {
            alert.initOwner(facilityTable.getScene().getWindow());
        }
        if (getClass().getResource("/css/theme.css") != null) {
            alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        }
        AppContext.getInstance().getDisplayAccessibilityManager().applyToRoot(alert.getDialogPane());
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == deleteBtn;
    }
}
