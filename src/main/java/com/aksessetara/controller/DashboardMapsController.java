package com.aksessetara.controller;

import com.aksessetara.api.OsmApiClient;
import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.service.MapService;
import com.aksessetara.service.PreferenceService;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;
import com.google.gson.Gson;
import javafx.animation.TranslateTransition;
import javafx.collections.FXCollections;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import netscape.javascript.JSObject;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Controller for 03-Dashboard-Maps: integrates OpenStreetMap + Leaflet + OSRM Routing in WebView
 * with an interactive Schematic Vector Canvas fallback for offline demos.
 */
public class DashboardMapsController {

    private static final Gson GSON = new Gson();

    @FXML
    private ComboBox<String> cityCombo;

    @FXML
    private ToggleButton toggleFacilitiesBtn;

    @FXML
    private ToggleButton togglePresenceBtn;

    @FXML
    private Button moveLocationBtn;

    @FXML
    private Button switchMapModeBtn;

    @FXML
    private Label mapStatusLabel;

    @FXML
    private StackPane mapContainer;

    @FXML
    private WebView mapWebView;

    @FXML
    private Canvas schematicCanvas;

    @FXML
    private VBox quickPanel;

    @FXML
    private Label facilityCountLabel;

    @FXML
    private Label presenceCountLabel;

    @FXML
    private Label nearestNameLabel;

    @FXML
    private Label nearestMetaLabel;

    @FXML
    private Label nearestFeatureBadge;

    @FXML
    private Label routeSummaryLabel;

    @FXML
    private ScrollPane facilityDrawer;

    @FXML
    private Label drawerFacilityTitle;

    @FXML
    private Label drawerFacilityMeta;

    @FXML
    private Label drawerFacilityCoords;

    @FXML
    private VBox drawerFeaturesBox;

    @FXML
    private VBox presenceDrawer;

    @FXML
    private Label drawerPresenceTitle;

    @FXML
    private Label drawerPresenceSubtitle;

    @FXML
    private Label drawerPresenceCoords;

    @FXML
    private Label drawerPresenceUpdated;

    @FXML
    private Label drawerPresenceDistance;

    @FXML
    private Label drawerPresenceBadge;

    private MainShellController mainShellController;
    private MapService mapService;
    private PreferenceService preferenceService;
    private WebEngine webEngine;
    private boolean leafletReady;
    private boolean schematicMode;
    private boolean moveLocationMode;
    private double schematicZoom = 1.0;
    private double[] pendingCenterCoords;

    private List<Facility> currentFacilities = List.of();
    private List<PresencePoint> currentPresencePoints = List.of();
    private List<double[]> currentRouteCoords = List.of();
    private Facility nearestFacility;
    private Facility selectedFacility;
    private PresencePoint selectedPresence;
    private final Map<Long, double[]> canvasFacilityCoords = new java.util.HashMap<>();
    private final Map<String, double[]> canvasPresenceCoords = new java.util.HashMap<>();

    // Bridge instance must stay strongly referenced so WebView JS callbacks are never garbage-collected
    private final JsBridge jsBridge = new JsBridge();

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.mapService = context.getMapService();
        this.preferenceService = context.getPreferenceService();

        cityCombo.setItems(FXCollections.observableArrayList(MapService.CITY_PRESETS.keySet()));
        cityCombo.getSelectionModel().select(mapService.getSelectedCity());

        schematicCanvas.widthProperty().bind(mapContainer.widthProperty());
        schematicCanvas.heightProperty().bind(mapContainer.heightProperty());
        schematicCanvas.widthProperty().addListener((obs, o, n) -> drawSchematicMap());
        schematicCanvas.heightProperty().addListener((obs, o, n) -> drawSchematicMap());
        schematicCanvas.setOnMouseClicked(this::handleSchematicClick);

        initWebView();
        refreshData(null);
    }

    public void setMainShellController(MainShellController mainShellController) {
        this.mainShellController = mainShellController;
    }

    private void initWebView() {
        webEngine = mapWebView.getEngine();
        mapContainer.widthProperty().addListener((obs, o, n) -> {
            if (leafletReady && !schematicMode) {
                execJs("invalidateMapSize()");
            }
        });
        mapContainer.heightProperty().addListener((obs, o, n) -> {
            if (leafletReady && !schematicMode) {
                execJs("invalidateMapSize()");
            }
        });

        webEngine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == Worker.State.SUCCEEDED) {
                Object winObj = execJs("window");
                if (winObj instanceof JSObject window) {
                    window.setMember("javaBridge", jsBridge);
                }
                Object ready = execJs(String.format(Locale.US,
                        "initMap(%.6f, %.6f)", mapService.getUserLatitude(), mapService.getUserLongitude()));
                if (Boolean.TRUE.equals(ready)) {
                    leafletReady = true;
                    mapStatusLabel.setText("Peta OpenStreetMap Aktif");
                    pushAllDataToLeaflet();
                } else {
                    enableSchematicMode("Mode Offline · Peta Skematik");
                }
            } else if (newState == Worker.State.FAILED) {
                enableSchematicMode("Mode Offline · Peta Skematik");
            }
        });

        URL htmlUrl = getClass().getResource("/map/leaflet-map.html");
        if (htmlUrl != null) {
            webEngine.load(htmlUrl.toExternalForm());
        } else {
            enableSchematicMode("Mode Skematik");
        }
    }

    private Object execJs(String script) {
        if (webEngine == null) {
            return null;
        }
        try {
            return webEngine.executeScript(script);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String safe(String value) {
        return value != null ? value : "";
    }

    public void refreshData(String searchQuery) {
        mapService.loadMapSnapshotAsync(searchQuery)
                .whenComplete((snapshot, error) -> AsyncUiRunner.runOnUi(() -> {
                    if (error != null || snapshot == null) {
                        mapStatusLabel.setText("Gagal memuat data peta.");
                        return;
                    }
                    this.currentFacilities = snapshot.facilities();
                    this.currentPresencePoints = snapshot.presencePoints();
                    this.nearestFacility = snapshot.nearestFacility();

                    facilityCountLabel.setText(String.valueOf(currentFacilities.size()));
                    presenceCountLabel.setText(String.valueOf(currentPresencePoints.size()));

                    if (nearestFacility != null) {
                        nearestNameLabel.setText(safe(nearestFacility.getFacilityName()));
                        nearestMetaLabel.setText(safe(nearestFacility.getCategoryName()) + " · "
                                + DistanceCalculator.formatDistance(snapshot.nearestDistanceMeters()));
                        nearestFeatureBadge.setText(nearestFacility.hasAvailableFeature("RAMP")
                                ? "✓  Ramp tersedia"
                                : "✓  Terdekat");
                    } else {
                        nearestNameLabel.setText("Belum ada fasilitas");
                        nearestMetaLabel.setText("Ubah pencarian atau kota");
                        nearestFeatureBadge.setText("?  Tidak ada hasil");
                    }

                    pushAllDataToLeaflet();
                    drawSchematicMap();
                }));
    }

    public void searchAndCenter(String query) {
        refreshData(query);
        if (query != null && !query.isBlank()) {
            mapService.geocodeAsync(query).whenComplete((resultOpt, err) -> AsyncUiRunner.runOnUi(() -> {
                if (err == null && resultOpt.isPresent()) {
                    OsmApiClient.GeocodeResult geo = resultOpt.get();
                    mapStatusLabel.setText("Lokasi ditemukan: " + geo.displayName());
                    if (leafletReady && !schematicMode) {
                        execJs(String.format(Locale.US, "recenter(%.6f, %.6f)",
                                geo.latitude(), geo.longitude()));
                    } else {
                        pendingCenterCoords = new double[]{geo.latitude(), geo.longitude()};
                    }
                }
            }));
        }
    }

    public void focusFacility(Facility facility) {
        if (facility == null) {
            return;
        }
        openFacilityDrawer(facility);
        if (leafletReady && !schematicMode) {
            execJs(String.format(Locale.US, "recenter(%.6f, %.6f)",
                    facility.getLatitude(), facility.getLongitude()));
        } else {
            pendingCenterCoords = new double[]{facility.getLatitude(), facility.getLongitude()};
        }
    }

    public void routeToFacility(Facility facility) {
        if (facility == null) {
            return;
        }
        openFacilityDrawer(facility);
        drawRouteTo(facility.getLatitude(), facility.getLongitude(), safe(facility.getFacilityName()));
    }

    private void pushAllDataToLeaflet() {
        if (!leafletReady) {
            return;
        }
        execJs(String.format(Locale.US, "setUserLocation(%.6f, %.6f)",
                mapService.getUserLatitude(), mapService.getUserLongitude()));

        List<Map<String, Object>> facPayload = new ArrayList<>();
        for (Facility f : currentFacilities) {
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("id", f.getFacilityId());
            item.put("name", safe(f.getFacilityName()));
            item.put("lat", f.getLatitude());
            item.put("lng", f.getLongitude());
            item.put("symbol", symbolForCategory(f.getCategoryName()));
            facPayload.add(item);
        }

        List<Map<String, Object>> presPayload = new ArrayList<>();
        for (PresencePoint p : currentPresencePoints) {
            double dist = DistanceCalculator.distanceMeters(
                    mapService.getUserLatitude(), mapService.getUserLongitude(), p.getLatitude(), p.getLongitude());
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("id", safe(p.getPresenceIdHash()));
            item.put("label", p.getAccessibilityPreference() != null
                    ? p.getAccessibilityPreference().getLabel() : "Pengguna disabilitas");
            item.put("distance", DistanceCalculator.formatDistance(dist));
            item.put("lat", p.getLatitude());
            item.put("lng", p.getLongitude());
            presPayload.add(item);
        }

        String facJson = GSON.toJson(facPayload);
        String presJson = GSON.toJson(presPayload);
        execJs("setFacilities(" + GSON.toJson(facJson) + ")");
        execJs("setPresencePoints(" + GSON.toJson(presJson) + ")");
        execJs("setLayerVisibility(" + toggleFacilitiesBtn.isSelected()
                + ", " + togglePresenceBtn.isSelected() + ")");

        if (currentRouteCoords != null && currentRouteCoords.size() >= 2) {
            String routeJson = GSON.toJson(currentRouteCoords);
            execJs("drawRoute(" + GSON.toJson(routeJson) + ")");
        } else if (pendingCenterCoords != null) {
            execJs(String.format(Locale.US, "recenter(%.6f, %.6f)",
                    pendingCenterCoords[0], pendingCenterCoords[1]));
            pendingCenterCoords = null;
        }
    }

    @FXML
    private void handleCityChanged() {
        String city = cityCombo.getValue();
        mapService.selectCityPreset(city);
        currentRouteCoords = List.of();
        pendingCenterCoords = null;
        if (leafletReady && !schematicMode) {
            execJs("clearRoute()");
            execJs(String.format(Locale.US, "recenter(%.6f, %.6f)",
                    mapService.getUserLatitude(), mapService.getUserLongitude()));
        }
        refreshData(null);
    }

    @FXML
    private void handleLayerToggle() {
        if (leafletReady && !schematicMode) {
            execJs("setLayerVisibility(" + toggleFacilitiesBtn.isSelected()
                    + ", " + togglePresenceBtn.isSelected() + ")");
        }
        drawSchematicMap();
    }

    @FXML
    private void handleToggleMoveLocation() {
        moveLocationMode = !moveLocationMode;
        moveLocationBtn.setText(moveLocationMode ? "◎  Klik Peta Sekarang…" : "◎  Geser Lokasi Anda");
        mapStatusLabel.setText(moveLocationMode
                ? "Klik titik mana saja di peta untuk memindahkan Lokasi Anda."
                : (schematicMode ? "Mode Skematik Aktif" : "Peta OpenStreetMap Aktif"));
    }

    @FXML
    private void handleToggleMapMode() {
        if (schematicMode) {
            schematicMode = false;
            mapWebView.setVisible(true);
            mapWebView.setManaged(true);
            schematicCanvas.setVisible(false);
            schematicCanvas.setManaged(false);
            switchMapModeBtn.setText("Mode Skematik");
            mapStatusLabel.setText(leafletReady ? "Peta OpenStreetMap Aktif" : "Menghubungkan ke OpenStreetMap…");
            pushAllDataToLeaflet();
        } else {
            enableSchematicMode("Mode Skematik Aktif");
        }
    }

    private void enableSchematicMode(String statusText) {
        schematicMode = true;
        mapWebView.setVisible(false);
        mapWebView.setManaged(false);
        schematicCanvas.setVisible(true);
        schematicCanvas.setManaged(true);
        switchMapModeBtn.setText("Mode OpenStreetMap");
        mapStatusLabel.setText(statusText);
        drawSchematicMap();
    }

    @FXML
    private void handleZoomIn() {
        if (schematicMode) {
            schematicZoom = Math.min(2.0, schematicZoom + 0.2);
            drawSchematicMap();
        } else if (leafletReady) {
            execJs("zoomIn()");
        }
    }

    @FXML
    private void handleZoomOut() {
        if (schematicMode) {
            schematicZoom = Math.max(0.6, schematicZoom - 0.2);
            drawSchematicMap();
        } else if (leafletReady) {
            execJs("zoomOut()");
        }
    }

    @FXML
    private void handleRecenter() {
        if (schematicMode) {
            schematicZoom = 1.0;
            drawSchematicMap();
        } else if (leafletReady) {
            execJs(String.format(Locale.US, "recenter(%.6f, %.6f)",
                    mapService.getUserLatitude(), mapService.getUserLongitude()));
        }
    }

    @FXML
    private void handleOpenNearestDetail() {
        if (nearestFacility != null) {
            openFacilityDrawer(nearestFacility);
        }
    }

    @FXML
    private void handleOpenSelectedFacilityDetail() {
        if (selectedFacility != null && mainShellController != null) {
            mainShellController.openFacilityDetail(selectedFacility);
        }
    }

    @FXML
    private void handleRouteToSelectedFacility() {
        if (selectedFacility != null) {
            drawRouteTo(selectedFacility.getLatitude(), selectedFacility.getLongitude(),
                    selectedFacility.getFacilityName());
        }
    }

    @FXML
    private void handleRouteToSelectedPresence() {
        if (selectedPresence != null) {
            drawRouteTo(selectedPresence.getLatitude(), selectedPresence.getLongitude(),
                    selectedPresence.getAccessibilityPreference().getLabel());
        }
    }

    @FXML
    private void handleCloseDrawers() {
        facilityDrawer.setVisible(false);
        facilityDrawer.setManaged(false);
        presenceDrawer.setVisible(false);
        presenceDrawer.setManaged(false);
    }

    private void drawRouteTo(double targetLat, double targetLng, String targetName) {
        mapStatusLabel.setText("Menghitung rute menuju " + targetName + "…");
        mapService.computeRouteAsync(targetLat, targetLng)
                .whenComplete((route, error) -> AsyncUiRunner.runOnUi(() -> {
                    if (error != null || route == null) {
                        mapStatusLabel.setText("Gagal menghitung rute.");
                        return;
                    }
                    this.currentRouteCoords = route.coordinates();
                    String distStr = DistanceCalculator.formatDistance(route.distanceMeters());
                    String modeStr = route.liveOsrmRoute() ? "Rute OSRM" : "Estimasi Jarak";
                    mapStatusLabel.setText(modeStr + " ke " + targetName + ": " + distStr);
                    routeSummaryLabel.setText("⌖  " + modeStr + " ke " + targetName + " (" + distStr + ")");

                    if (leafletReady && !schematicMode) {
                        String json = GSON.toJson(route.coordinates());
                        execJs("drawRoute(" + GSON.toJson(json) + ")");
                    } else {
                        drawSchematicMap();
                    }
                }));
    }

    private void openFacilityDrawer(Facility facility) {
        this.selectedFacility = facility;
        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                facility.getLatitude(), facility.getLongitude());

        drawerFacilityTitle.setText(facility.getFacilityName());
        drawerFacilityMeta.setText(facility.getCategoryName() + " · " + DistanceCalculator.formatDistance(dist));
        drawerFacilityCoords.setText(String.format(Locale.US, "⌖  %.4f, %.4f",
                facility.getLatitude(), facility.getLongitude()));

        drawerFeaturesBox.getChildren().clear();
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            HBox row = new HBox(8.0);
            Label nameLabel = new Label(item.getFeatureName());
            nameLabel.getStyleClass().add("body-text");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label badge = new Label(item.getAvailability().getBadgeText());
            if (item.getAvailability() == AvailabilityStatus.AVAILABLE) {
                badge.getStyleClass().add("badge-available");
            } else if (item.getAvailability() == AvailabilityStatus.UNAVAILABLE) {
                badge.getStyleClass().add("badge-unavailable");
            } else {
                badge.getStyleClass().add("badge-unknown");
            }
            row.getChildren().addAll(nameLabel, spacer, badge);
            drawerFeaturesBox.getChildren().add(row);
        }

        presenceDrawer.setVisible(false);
        presenceDrawer.setManaged(false);
        slideInNode(facilityDrawer);
    }

    private void openPresenceDrawer(PresencePoint point) {
        this.selectedPresence = point;
        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                point.getLatitude(), point.getLongitude());

        drawerPresenceTitle.setText(point.getAccessibilityPreference().getLabel());
        drawerPresenceSubtitle.setText("♿  " + point.getAssistanceStatus().getLabel());
        drawerPresenceCoords.setText(String.format(Locale.US, "⌖  %.4f, %.4f",
                point.getLatitude(), point.getLongitude()));
        drawerPresenceUpdated.setText(point.getUpdatedAt() != null ? point.getUpdatedAt() : "Diperbarui sekarang");
        drawerPresenceDistance.setText(DistanceCalculator.formatDistance(dist) + " dari lokasi Anda");
        drawerPresenceBadge.setText(point.getAssistanceStatus() == AssistanceStatus.NEEDS_ASSISTANCE
                ? "♿  NEEDS ASSISTANCE"
                : "✓  ACTIVE PRESENCE");

        facilityDrawer.setVisible(false);
        facilityDrawer.setManaged(false);
        slideInNode(presenceDrawer);
    }

    private void slideInNode(javafx.scene.Node drawer) {
        drawer.setVisible(true);
        drawer.setManaged(true);
        drawer.setTranslateX(80.0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(250), drawer);
        slide.setFromX(80.0);
        slide.setToX(0.0);
        slide.play();
    }

    private void drawSchematicMap() {
        if (!schematicMode) {
            return;
        }
        double w = schematicCanvas.getWidth();
        double h = schematicCanvas.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        GraphicsContext gc = schematicCanvas.getGraphicsContext2D();
        gc.setFill(Color.web("#EFEAD8"));
        gc.fillRect(0, 0, w, h);

        // City blocks matching Figma schematic street grid
        gc.setFill(Color.web("#E3DEC9"));
        for (double x = 28; x < w - 40; x += 96) {
            for (double y = 24; y < h - 40; y += 86) {
                gc.fillRoundRect(x, y, 68, 60, 8, 8);
            }
        }

        // Main avenue roads
        gc.setStroke(Color.web("#FFFFFF"));
        gc.setLineWidth(14);
        gc.strokeLine(w * 0.32, 0, w * 0.42, h);
        gc.strokeLine(0, h * 0.56, w, h * 0.48);

        gc.setFill(Color.web("#DCE8D5"));
        gc.fillRoundRect(w * 0.52, h * 0.58, 130, 86, 14, 14);

        gc.setFill(Color.web("#00105B"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        gc.fillText("Jl. M.H. Thamrin", w * 0.36, 44);
        gc.fillText("Jl. Kebon Sirih", w * 0.58, h * 0.45);
        gc.fillText("Taman Kota", w * 0.55, h * 0.68);

        double centerLat = mapService.getUserLatitude();
        double centerLng = mapService.getUserLongitude();
        double scale = 11500.0 * schematicZoom;

        if (currentRouteCoords.size() >= 2) {
            gc.setStroke(Color.web("#6061B6"));
            gc.setLineWidth(4.0);
            for (int i = 0; i < currentRouteCoords.size() - 1; i++) {
                double[] p1 = project(currentRouteCoords.get(i)[0], currentRouteCoords.get(i)[1], centerLat, centerLng, w, h, scale);
                double[] p2 = project(currentRouteCoords.get(i + 1)[0], currentRouteCoords.get(i + 1)[1], centerLat, centerLng, w, h, scale);
                gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);
            }
        }

        canvasFacilityCoords.clear();
        if (toggleFacilitiesBtn.isSelected()) {
            for (Facility f : currentFacilities) {
                double[] pt = project(f.getLatitude(), f.getLongitude(), centerLat, centerLng, w, h, scale);
                canvasFacilityCoords.put(f.getFacilityId(), pt);
                gc.setFill(Color.web("#00105B"));
                gc.fillOval(pt[0] - 16, pt[1] - 16, 32, 32);
                gc.setFill(Color.WHITE);
                gc.fillText(symbolForCategory(f.getCategoryName()), pt[0] - 5, pt[1] + 5);
            }
        }

        canvasPresenceCoords.clear();
        if (togglePresenceBtn.isSelected()) {
            for (PresencePoint p : currentPresencePoints) {
                double[] pt = project(p.getLatitude(), p.getLongitude(), centerLat, centerLng, w, h, scale);
                canvasPresenceCoords.put(p.getPresenceIdHash(), pt);
                gc.setFill(Color.rgb(201, 181, 224, 0.55));
                gc.fillOval(pt[0] - 26, pt[1] - 26, 52, 52);
                gc.setFill(Color.web("#6061B6"));
                gc.fillOval(pt[0] - 15, pt[1] - 15, 30, 30);
                gc.setFill(Color.WHITE);
                gc.fillText("♿", pt[0] - 6, pt[1] + 5);
            }
        }

        // User location pin
        double[] userPt = project(centerLat, centerLng, centerLat, centerLng, w, h, scale);
        gc.setFill(Color.web("#6061B6"));
        gc.fillOval(userPt[0] - 14, userPt[1] - 14, 28, 28);
        gc.setFill(Color.WHITE);
        gc.fillText("◎", userPt[0] - 6, userPt[1] + 5);
        gc.setFill(Color.web("#00105B"));
        gc.fillText("Lokasi Anda", userPt[0] - 32, userPt[1] + 28);
    }

    private void handleSchematicClick(MouseEvent event) {
        double x = event.getX();
        double y = event.getY();

        if (moveLocationMode) {
            double w = schematicCanvas.getWidth();
            double h = schematicCanvas.getHeight();
            double scale = 11500.0 * schematicZoom;
            double newLat = mapService.getUserLatitude() - (y - h / 2.0) / scale;
            double newLng = mapService.getUserLongitude() + (x - w / 2.0) / scale;
            mapService.setUserLocation(newLat, newLng);
            moveLocationMode = false;
            moveLocationBtn.setText("◎  Geser Lokasi Anda");
            preferenceService.syncPresenceLocationIfSharedAsync()
                    .whenComplete((v, err) -> AsyncUiRunner.runOnUi(() -> refreshData(null)));
            return;
        }

        for (Map.Entry<String, double[]> entry : canvasPresenceCoords.entrySet()) {
            if (Math.hypot(x - entry.getValue()[0], y - entry.getValue()[1]) <= 24) {
                currentPresencePoints.stream()
                        .filter(p -> p.getPresenceIdHash().equals(entry.getKey()))
                        .findFirst()
                        .ifPresent(this::openPresenceDrawer);
                return;
            }
        }
        for (Map.Entry<Long, double[]> entry : canvasFacilityCoords.entrySet()) {
            if (Math.hypot(x - entry.getValue()[0], y - entry.getValue()[1]) <= 20) {
                currentFacilities.stream()
                        .filter(f -> f.getFacilityId() == entry.getKey())
                        .findFirst()
                        .ifPresent(this::openFacilityDrawer);
                return;
            }
        }
    }

    private static double[] project(double lat, double lng, double centerLat, double centerLng,
                                    double w, double h, double scale) {
        double x = w / 2.0 + (lng - centerLng) * scale;
        double y = h / 2.0 - (lat - centerLat) * scale;
        return new double[]{x, y};
    }

    private static String symbolForCategory(String category) {
        if (category == null) {
            return "▣";
        }
        if (category.toLowerCase(Locale.ROOT).contains("rumah sakit")) {
            return "+";
        }
        if (category.toLowerCase(Locale.ROOT).contains("pendidikan")) {
            return "▤";
        }
        if (category.toLowerCase(Locale.ROOT).contains("publik")) {
            return "♿";
        }
        return "▣";
    }

    /**
     * JavaScript bridge exposed as window.javaBridge inside Leaflet WebView.
     */
    public class JsBridge {

        public void onMapOffline() {
            AsyncUiRunner.runOnUi(() -> enableSchematicMode("Mode Offline · Peta Skematik"));
        }

        public void onTileError() {
            AsyncUiRunner.runOnUi(() -> enableSchematicMode("Mode Offline · Peta Skematik"));
        }

        public void onFacilitySelected(long facilityId) {
            AsyncUiRunner.runOnUi(() -> currentFacilities.stream()
                    .filter(f -> f.getFacilityId() == facilityId)
                    .findFirst()
                    .ifPresent(DashboardMapsController.this::openFacilityDrawer));
        }

        public void onPresenceSelected(String presenceIdHash) {
            AsyncUiRunner.runOnUi(() -> currentPresencePoints.stream()
                    .filter(p -> p.getPresenceIdHash().equals(presenceIdHash))
                    .findFirst()
                    .ifPresent(DashboardMapsController.this::openPresenceDrawer));
        }

        public void onMapClicked(double lat, double lng) {
            AsyncUiRunner.runOnUi(() -> {
                if (moveLocationMode) {
                    mapService.setUserLocation(lat, lng);
                    moveLocationMode = false;
                    moveLocationBtn.setText("◎  Geser Lokasi Anda");
                    mapStatusLabel.setText("Lokasi Anda dipindahkan.");
                    preferenceService.syncPresenceLocationIfSharedAsync()
                            .whenComplete((v, err) -> AsyncUiRunner.runOnUi(() -> refreshData(null)));
                }
            });
        }
    }
}
