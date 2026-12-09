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
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import netscape.javascript.JSObject;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Controller for 03-Dashboard-Maps: integrates OpenStreetMap + Leaflet + OSRM Routing in WebView
 * alongside an interactive pan/zoom SchematicMapView with direct user-location dragging.
 */
public class DashboardMapsController {

    private static final Gson GSON = new Gson();

    @FXML private ComboBox<String> cityCombo;
    @FXML private ToggleButton toggleFacilitiesBtn;
    @FXML private ToggleButton togglePresenceBtn;
    @FXML private ToggleButton moveLocationBtn;
    @FXML private Button switchMapModeBtn;
    @FXML private Label mapStatusLabel;

    @FXML private StackPane mapContainer;
    @FXML private WebView mapWebView;
    @FXML private Pane schematicHostPane;
    @FXML private Canvas schematicCanvas;
    @FXML private HBox moveLocationBanner;
    @FXML private Label mapHintPill;

    @FXML private VBox quickPanel;
    @FXML private Label userCoordsLabel;
    @FXML private Label facilityCountLabel;
    @FXML private Label presenceCountLabel;
    @FXML private Label nearestNameLabel;
    @FXML private Label nearestMetaLabel;
    @FXML private Label nearestFeatureBadge;
    @FXML private Label routeSummaryLabel;

    @FXML private ScrollPane facilityDrawer;
    @FXML private Label drawerFacilityTitle;
    @FXML private Label drawerFacilityMeta;
    @FXML private Label drawerFacilityCoords;
    @FXML private VBox drawerFeaturesBox;

    @FXML private VBox presenceDrawer;
    @FXML private Label drawerPresenceTitle;
    @FXML private Label drawerPresenceSubtitle;
    @FXML private Label drawerPresenceCoords;
    @FXML private Label drawerPresenceUpdated;
    @FXML private Label drawerPresenceDistance;
    @FXML private Label drawerPresenceBadge;

    private MainShellController mainShellController;
    private MapService mapService;
    private PreferenceService preferenceService;
    private SchematicMapView schematicMapView;
    private WebEngine webEngine;
    private boolean leafletReady;
    private boolean schematicMode;
    private boolean moveLocationMode;
    private double[] pendingCenterCoords;
    private double[] activeRouteTarget;
    private String activeRouteTargetName;

    private List<Facility> currentFacilities = List.of();
    private List<PresencePoint> currentPresencePoints = List.of();
    private List<double[]> currentRouteCoords = List.of();
    private Facility nearestFacility;
    private Facility selectedFacility;
    private PresencePoint selectedPresence;

    // Bridge instance must stay strongly referenced so WebView JS callbacks are never garbage-collected
    private final JsBridge jsBridge = new JsBridge();

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.mapService = context.getMapService();
        this.preferenceService = context.getPreferenceService();

        cityCombo.setItems(FXCollections.observableArrayList(MapService.CITY_PRESETS.keySet()));
        cityCombo.getSelectionModel().select(mapService.getSelectedCity());

        this.schematicMapView = new SchematicMapView(
                schematicHostPane,
                schematicCanvas,
                mapService.getUserLatitude(),
                mapService.getUserLongitude()
        );
        this.schematicMapView.setCallbacks(
                this::openFacilityDrawer,
                this::openPresenceDrawer,
                this::applyMovedUserLocation
        );

        updateUserCoordsLabel();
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
                    if (!schematicMode) {
                        mapStatusLabel.setText("Peta OpenStreetMap Aktif");
                        pushAllDataToLeaflet();
                    }
                } else {
                    enableSchematicMode("Mode Luring · Peta Skematik Interaktif");
                }
            } else if (newState == Worker.State.FAILED) {
                enableSchematicMode("Mode Luring · Peta Skematik Interaktif");
            }
        });

        URL htmlUrl = getClass().getResource("/map/leaflet-map.html");
        if (htmlUrl != null) {
            webEngine.load(htmlUrl.toExternalForm());
        } else {
            enableSchematicMode("Mode Skematik Interaktif");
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

    private void updateUserCoordsLabel() {
        if (userCoordsLabel != null) {
            userCoordsLabel.setText(String.format(Locale.US, "%.4f, %.4f · %s",
                    mapService.getUserLatitude(),
                    mapService.getUserLongitude(),
                    safe(mapService.getSelectedCity())));
        }
    }

    public void refreshData(String searchQuery) {
        updateUserCoordsLabel();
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

                    // Update open drawer distance live if one is currently shown
                    if (facilityDrawer.isVisible() && selectedFacility != null) {
                        double d = DistanceCalculator.distanceMeters(
                                mapService.getUserLatitude(), mapService.getUserLongitude(),
                                selectedFacility.getLatitude(), selectedFacility.getLongitude());
                        drawerFacilityMeta.setText(safe(selectedFacility.getCategoryName()) + " · "
                                + DistanceCalculator.formatDistance(d));
                    } else if (presenceDrawer.isVisible() && selectedPresence != null) {
                        double d = DistanceCalculator.distanceMeters(
                                mapService.getUserLatitude(), mapService.getUserLongitude(),
                                selectedPresence.getLatitude(), selectedPresence.getLongitude());
                        drawerPresenceDistance.setText(DistanceCalculator.formatDistance(d) + " dari lokasi Anda");
                    }

                    pushAllDataToLeaflet();
                    schematicMapView.setData(
                            currentFacilities,
                            currentPresencePoints,
                            mapService.getUserLatitude(),
                            mapService.getUserLongitude(),
                            mapService.getSelectedCity()
                    );
                }));
    }

    public void searchAndCenter(String query) {
        refreshData(query);
        if (query != null && !query.isBlank()) {
            mapService.geocodeAsync(query).whenComplete((resultOpt, err) -> AsyncUiRunner.runOnUi(() -> {
                if (err == null && resultOpt.isPresent()) {
                    OsmApiClient.GeocodeResult geo = resultOpt.get();
                    mapStatusLabel.setText("Lokasi ditemukan: " + geo.displayName());
                    schematicMapView.centerCamera(geo.latitude(), geo.longitude(), false);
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
        schematicMapView.centerCamera(facility.getLatitude(), facility.getLongitude(), false);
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
        execJs("setMoveMode(" + moveLocationMode + ")");

        List<Map<String, Object>> facPayload = new ArrayList<>();
        for (Facility f : currentFacilities) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", f.getFacilityId());
            item.put("name", safe(f.getFacilityName()));
            item.put("lat", f.getLatitude());
            item.put("lng", f.getLongitude());
            item.put("symbol", SchematicMapView.symbolForCategory(f.getCategoryName()));
            facPayload.add(item);
        }

        List<Map<String, Object>> presPayload = new ArrayList<>();
        for (PresencePoint p : currentPresencePoints) {
            double dist = DistanceCalculator.distanceMeters(
                    mapService.getUserLatitude(), mapService.getUserLongitude(), p.getLatitude(), p.getLongitude());
            Map<String, Object> item = new HashMap<>();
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
        activeRouteTarget = null;
        activeRouteTargetName = null;
        pendingCenterCoords = null;

        schematicMapView.setRouteCoords(List.of());
        schematicMapView.centerCamera(mapService.getUserLatitude(), mapService.getUserLongitude(), true);

        if (leafletReady && !schematicMode) {
            execJs("clearRoute()");
            execJs(String.format(Locale.US, "recenter(%.6f, %.6f)",
                    mapService.getUserLatitude(), mapService.getUserLongitude()));
        }
        refreshData(null);
    }

    @FXML
    private void handleLayerToggle() {
        boolean showFac = toggleFacilitiesBtn.isSelected();
        boolean showPres = togglePresenceBtn.isSelected();
        if (leafletReady && !schematicMode) {
            execJs("setLayerVisibility(" + showFac + ", " + showPres + ")");
        }
        schematicMapView.setLayerVisibility(showFac, showPres);
    }

    @FXML
    private void handleActivateMoveLocation() {
        setMoveLocationModeState(true);
    }

    @FXML
    private void handleCancelMoveLocation() {
        setMoveLocationModeState(false);
    }

    @FXML
    private void handleToggleMoveLocation() {
        setMoveLocationModeState(moveLocationBtn.isSelected());
    }

    private void setMoveLocationModeState(boolean active) {
        this.moveLocationMode = active;
        moveLocationBtn.setSelected(active);
        moveLocationBtn.setText(active ? "✓  Pilih Titik di Peta…" : "◎  Geser Lokasi Anda");

        moveLocationBanner.setVisible(active);
        moveLocationBanner.setManaged(active);

        schematicMapView.setMoveLocationMode(active);
        if (leafletReady) {
            execJs("setMoveMode(" + active + ")");
        }

        mapStatusLabel.setText(active
                ? "Klik titik mana saja di peta untuk memindahkan Lokasi Anda."
                : (schematicMode ? "Mode Skematik Interaktif Aktif" : "Peta OpenStreetMap Aktif"));
    }

    private void applyMovedUserLocation(double newLat, double newLng) {
        mapService.setUserLocation(newLat, newLng);
        setMoveLocationModeState(false);
        updateUserCoordsLabel();

        // Instant visual feedback on both maps before background cloud sync completes
        schematicMapView.setData(currentFacilities, currentPresencePoints, newLat, newLng, mapService.getSelectedCity());
        if (leafletReady && !schematicMode) {
            execJs(String.format(Locale.US, "setUserLocation(%.6f, %.6f)", newLat, newLng));
        }
        mapStatusLabel.setText(String.format(Locale.US,
                "✓  Lokasi Anda dipindahkan ke %.4f, %.4f · Jarak diperbarui", newLat, newLng));

        if (activeRouteTarget != null && activeRouteTargetName != null) {
            drawRouteTo(activeRouteTarget[0], activeRouteTarget[1], activeRouteTargetName);
        }

        preferenceService.syncPresenceLocationIfSharedAsync()
                .whenComplete((v, err) -> AsyncUiRunner.runOnUi(() -> refreshData(null)));
    }

    @FXML
    private void handleToggleMapMode() {
        if (schematicMode) {
            schematicMode = false;
            schematicMapView.setActive(false);
            mapWebView.setVisible(true);
            mapWebView.setManaged(true);
            switchMapModeBtn.setText("Mode Skematik");
            mapHintPill.setText("Seret pin ◎ di peta untuk menggeser Lokasi Anda");
            mapStatusLabel.setText(leafletReady ? "Peta OpenStreetMap Aktif" : "Menghubungkan ke OpenStreetMap…");
            pushAllDataToLeaflet();
        } else {
            enableSchematicMode("Mode Skematik Interaktif Aktif");
        }
    }

    private void enableSchematicMode(String statusText) {
        schematicMode = true;
        mapWebView.setVisible(false);
        mapWebView.setManaged(false);
        switchMapModeBtn.setText("Mode OpenStreetMap");
        mapHintPill.setText("Seret peta · Gulir untuk perbesar · Seret pin ◎ untuk pindah lokasi");
        mapStatusLabel.setText(statusText);
        schematicMapView.centerCamera(mapService.getUserLatitude(), mapService.getUserLongitude(), false);
        schematicMapView.setActive(true);
    }

    @FXML
    private void handleZoomIn() {
        if (schematicMode) {
            schematicMapView.zoomBy(0.25);
        } else if (leafletReady) {
            execJs("zoomIn()");
        }
    }

    @FXML
    private void handleZoomOut() {
        if (schematicMode) {
            schematicMapView.zoomBy(-0.25);
        } else if (leafletReady) {
            execJs("zoomOut()");
        }
    }

    @FXML
    private void handleRecenter() {
        if (schematicMode) {
            schematicMapView.centerCamera(mapService.getUserLatitude(), mapService.getUserLongitude(), true);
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
                    safe(selectedFacility.getFacilityName()));
        }
    }

    @FXML
    private void handleRouteToSelectedPresence() {
        if (selectedPresence != null) {
            String label = selectedPresence.getAccessibilityPreference() != null
                    ? selectedPresence.getAccessibilityPreference().getLabel()
                    : "Titik Keberadaan";
            drawRouteTo(selectedPresence.getLatitude(), selectedPresence.getLongitude(), label);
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
        this.activeRouteTarget = new double[]{targetLat, targetLng};
        this.activeRouteTargetName = targetName;
        mapStatusLabel.setText("Menghitung rute menuju " + targetName + "…");
        mapService.computeRouteAsync(targetLat, targetLng)
                .whenComplete((route, error) -> AsyncUiRunner.runOnUi(() -> {
                    if (error != null || route == null) {
                        mapStatusLabel.setText("Gagal menghitung rute.");
                        return;
                    }
                    this.currentRouteCoords = route.coordinates();
                    String distStr = DistanceCalculator.formatDistance(route.distanceMeters());
                    String modeStr = route.liveOsrmRoute() ? "Rute Jalan Kaki" : "Estimasi Jarak";
                    mapStatusLabel.setText("✓  " + modeStr + " ke " + targetName + ": " + distStr);
                    routeSummaryLabel.setText("⌖  " + modeStr + " ke " + targetName + " (" + distStr + ")");

                    schematicMapView.setRouteCoords(route.coordinates());
                    if (leafletReady && !schematicMode) {
                        String json = GSON.toJson(route.coordinates());
                        execJs("drawRoute(" + GSON.toJson(json) + ")");
                    }
                }));
    }

    private void openFacilityDrawer(Facility facility) {
        this.selectedFacility = facility;
        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                facility.getLatitude(), facility.getLongitude());

        drawerFacilityTitle.setText(safe(facility.getFacilityName()));
        drawerFacilityMeta.setText(safe(facility.getCategoryName()) + " · " + DistanceCalculator.formatDistance(dist));
        drawerFacilityCoords.setText(String.format(Locale.US, "⌖  %.4f, %.4f",
                facility.getLatitude(), facility.getLongitude()));

        drawerFeaturesBox.getChildren().clear();
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            HBox row = new HBox(8.0);
            Label nameLabel = new Label(safe(item.getFeatureName()));
            nameLabel.getStyleClass().add("body-text");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            AvailabilityStatus status = item.getAvailability() != null
                    ? item.getAvailability() : AvailabilityStatus.UNKNOWN;
            Label badge = new Label(status.getBadgeText());
            if (status == AvailabilityStatus.AVAILABLE) {
                badge.getStyleClass().add("badge-available");
            } else if (status == AvailabilityStatus.UNAVAILABLE) {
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

        drawerPresenceTitle.setText(point.getAccessibilityPreference() != null
                ? point.getAccessibilityPreference().getLabel() : "Pengguna disabilitas");
        drawerPresenceSubtitle.setText("♿  " + (point.getAssistanceStatus() != null
                ? point.getAssistanceStatus().getLabel() : ""));
        drawerPresenceCoords.setText(String.format(Locale.US, "⌖  %.4f, %.4f",
                point.getLatitude(), point.getLongitude()));
        drawerPresenceUpdated.setText(point.getUpdatedAt() != null && !point.getUpdatedAt().isBlank()
                ? point.getUpdatedAt() : "Diperbarui sekarang");
        drawerPresenceDistance.setText(DistanceCalculator.formatDistance(dist) + " dari lokasi Anda");
        drawerPresenceBadge.setText(point.getAssistanceStatus() == AssistanceStatus.NEEDS_ASSISTANCE
                ? "♿  BUTUH PENDAMPING"
                : "✓  LOKASI AKTIF");

        facilityDrawer.setVisible(false);
        facilityDrawer.setManaged(false);
        slideInNode(presenceDrawer);
    }

    private void slideInNode(javafx.scene.Node drawer) {
        drawer.setVisible(true);
        drawer.setManaged(true);
        drawer.setTranslateX(80.0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(240), drawer);
        slide.setFromX(80.0);
        slide.setToX(0.0);
        slide.play();
    }

    /**
     * JavaScript bridge exposed as window.javaBridge inside Leaflet WebView.
     */
    public class JsBridge {

        public void onMapOffline() {
            AsyncUiRunner.runOnUi(() -> enableSchematicMode("Mode Luring · Peta Skematik Interaktif"));
        }

        public void onTileError() {
            AsyncUiRunner.runOnUi(() -> enableSchematicMode("Mode Luring · Peta Skematik Interaktif"));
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

        public void onUserPinDragged(double lat, double lng) {
            AsyncUiRunner.runOnUi(() -> applyMovedUserLocation(lat, lng));
        }

        public void onMapClicked(double lat, double lng) {
            AsyncUiRunner.runOnUi(() -> {
                if (moveLocationMode) {
                    applyMovedUserLocation(lat, lng);
                }
            });
        }
    }
}
