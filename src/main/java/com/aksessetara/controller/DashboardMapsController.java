package com.aksessetara.controller;

import com.aksessetara.api.OsmApiClient;
import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.CoordinateAccuracy;
import com.aksessetara.enums.DataConfidence;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.service.BookmarkService;
import com.aksessetara.service.DisplayAccessibilityManager;
import com.aksessetara.service.MapService;
import com.aksessetara.service.PreferenceService;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;
import com.aksessetara.util.FeatureIconFactory;
import com.google.gson.Gson;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.collections.FXCollections;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.AccessibleRole;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Polygon;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Popup;
import javafx.stage.Screen;
import javafx.stage.Window;
import javafx.util.Duration;
import netscape.javascript.JSObject;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Controller for 03-Dashboard-Maps: integrates OpenStreetMap + Leaflet + OSRM Routing in WebView
 * alongside an interactive pan/zoom SchematicMapView with direct user-location dragging.
 */
public class DashboardMapsController {

    private static final Gson GSON = new Gson();

    @FXML private ComboBox<String> cityCombo;
    @FXML private HBox offlineBanner;
    @FXML private ToggleButton toggleFacilitiesBtn;
    @FXML private ToggleButton toggleProfileMatchBtn;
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
    @FXML private Label nearbyListHintLabel;
    @FXML private VBox nearbyFacilitiesBox;

    @FXML private ScrollPane facilityDrawer;
    @FXML private Label drawerFacilityTitle;
    @FXML private Label drawerFacilityStatus;
    @FXML private Label drawerFacilityVerifiedDate;
    @FXML private Label drawerFacilityMeta;
    @FXML private Label drawerFacilityCoords;
    @FXML private Label drawerFacilityCoordAccuracy;
    @FXML private VBox drawerFeaturesBox;
    @FXML private Button drawerFavoriteBtn;
    @FXML private Button drawerRouteBtn;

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
    private BookmarkService bookmarkService;
    private DisplayAccessibilityManager displayManager;
    private boolean isAdmin;
    private boolean selectedFacilityBookmarked;
    private AccessibilityPreference userPreference = AccessibilityPreference.WHEELCHAIR;
    private SchematicMapView schematicMapView;
    private WebEngine webEngine;
    private boolean leafletReady;
    private boolean schematicMode;
    private boolean moveLocationMode;
    private double[] pendingCenterCoords;
    private double[] activeRouteTarget;
    private String activeRouteTargetName;
    private String lastSearchQuery;
    private boolean fitAreaOnNextLoad;
    private long snapshotRequestSeq;

    private List<Facility> currentFacilities = List.of();
    private List<PresencePoint> currentPresencePoints = List.of();
    private List<double[]> currentRouteCoords = List.of();
    private Facility nearestFacility;
    private Facility selectedFacility;
    private PresencePoint selectedPresence;
    private Popup activeFeaturePopover;
    private HBox activeFeatureRow;
    private Button activeFeatureDotBtn;
    private boolean activeFeaturePopoverPinned;
    private Button lastPopoverAnchorBtn;
    private boolean lastPopoverWasPinned;
    private long lastPopoverHiddenAtMs;
    private PauseTransition hoverShowTimer;
    private PauseTransition hoverHideTimer;

    // Bridge instance must stay strongly referenced so WebView JS callbacks are never garbage-collected
    private final JsBridge jsBridge = new JsBridge();

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.mapService = context.getMapService();
        this.preferenceService = context.getPreferenceService();
        this.bookmarkService = context.getBookmarkService();
        this.displayManager = context.getDisplayAccessibilityManager();
        Optional<User> currentUser = context.getAuthService().getCurrentSession().map(UserSession::getUser);
        this.isAdmin = currentUser.map(User::isAdmin).orElse(false);
        this.userPreference = currentUser
                .map(User::getAccessibilityPreference)
                .orElse(AccessibilityPreference.WHEELCHAIR);

        if (toggleProfileMatchBtn != null) {
            toggleProfileMatchBtn.setVisible(!isAdmin);
            toggleProfileMatchBtn.setManaged(!isAdmin);
            if (isAdmin) {
                toggleProfileMatchBtn.setSelected(false);
            }
        }
        if (facilityDrawer != null) {
            facilityDrawer.vvalueProperty().addListener((obs, oldVal, newVal) -> hideActiveFeaturePopover());
        }

        cityCombo.setItems(FXCollections.observableArrayList(MapService.CITY_PRESETS.keySet()));
        cityCombo.getSelectionModel().select(mapService.getSelectedCity());

        this.schematicMapView = new SchematicMapView(
                schematicHostPane,
                schematicCanvas,
                mapService.getUserLatitude(),
                mapService.getUserLongitude()
        );
        this.schematicMapView.setReduceMotion(displayManager.isReduceMotion());
        this.schematicMapView.setCallbacks(
                this::openFacilityDrawer,
                this::openPresenceDrawer,
                this::applyMovedUserLocation
        );

        updateUserCoordsLabel();
        mapWebView.setAccessibleText(
                "Peta interaktif OpenStreetMap. Pengguna keyboard dapat menjelajah melalui daftar Fasilitas di Sekitar pada panel kanan."
        );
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
                    enableSchematicMode("Mode Luring · Peta Skematik Ilustrasi");
                }
            } else if (newState == Worker.State.FAILED) {
                enableSchematicMode("Mode Luring · Peta Skematik Ilustrasi");
            }
        });

        URL htmlUrl = getClass().getResource("/map/leaflet-map.html");
        if (htmlUrl != null) {
            webEngine.load(htmlUrl.toExternalForm());
        } else {
            enableSchematicMode("Peta Skematik Ilustrasi");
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
        this.lastSearchQuery = searchQuery;
        final long requestId = ++snapshotRequestSeq;
        boolean matchProfileOnly = !isAdmin && toggleProfileMatchBtn != null && toggleProfileMatchBtn.isSelected();
        updateUserCoordsLabel();
        mapService.loadMapSnapshotAsync(searchQuery, false)
                .whenComplete((snapshot, error) -> AsyncUiRunner.runOnUi(() -> {
                    if (requestId != snapshotRequestSeq) {
                        return;
                    }
                    if (error != null || snapshot == null) {
                        mapStatusLabel.setText("Gagal memuat data peta.");
                        return;
                    }
                    if (offlineBanner != null) {
                        offlineBanner.setVisible(snapshot.offlineFallback());
                        offlineBanner.setManaged(snapshot.offlineFallback());
                    }

                    List<Facility> facilities = snapshot.facilities();
                    if (matchProfileOnly) {
                        facilities = facilities.stream()
                                .filter(f -> f.matchesPreference(userPreference))
                                .toList();
                    }

                    this.currentFacilities = facilities;
                    this.currentPresencePoints = snapshot.presencePoints();
                    this.nearestFacility = facilities.isEmpty() ? null : facilities.get(0);
                    double nearestDist = nearestFacility != null
                            ? DistanceCalculator.distanceMeters(
                                    mapService.getUserLatitude(), mapService.getUserLongitude(),
                                    nearestFacility.getLatitude(), nearestFacility.getLongitude())
                            : 0.0;

                    facilityCountLabel.setText(String.valueOf(currentFacilities.size()));
                    presenceCountLabel.setText(String.valueOf(currentPresencePoints.size()));

                    if (nearestFacility != null) {
                        nearestNameLabel.setText(safe(nearestFacility.getFacilityName()));
                        nearestMetaLabel.setText(safe(nearestFacility.getCategoryName()) + " · "
                                + DistanceCalculator.formatDistance(nearestDist));
                        String badgeText = buildNearestBadgeText(nearestFacility);
                        nearestFeatureBadge.setText(badgeText);
                        boolean hasAvail = badgeText.startsWith("✓");
                        nearestFeatureBadge.getStyleClass().removeAll("badge-available", "badge-unknown");
                        nearestFeatureBadge.getStyleClass().add(hasAvail ? "badge-available" : "badge-unknown");
                    } else {
                        nearestNameLabel.setText("Belum ada fasilitas");
                        nearestMetaLabel.setText("Ubah penyaring atau kota");
                        nearestFeatureBadge.setText("?  Belum ada hasil");
                        nearestFeatureBadge.getStyleClass().removeAll("badge-available", "badge-unknown");
                        nearestFeatureBadge.getStyleClass().add("badge-unknown");
                    }

                    renderNearbyFacilitiesList();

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

                    if (fitAreaOnNextLoad) {
                        fitAreaOnNextLoad = false;
                        fitFacilitiesToCurrentArea();
                    }
                }));
    }

    private String buildNearestBadgeText(Facility facility) {
        if (facility.getAccessibilityItems() != null) {
            for (FacilityAccessibility item : facility.getAccessibilityItems()) {
                if (item.getAvailability() == AvailabilityStatus.AVAILABLE
                        && item.getFeatureName() != null && !item.getFeatureName().isBlank()) {
                    return "✓  " + item.getFeatureName() + " tersedia";
                }
            }
        }
        return "?  Belum ada data";
    }

    private void renderNearbyFacilitiesList() {
        if (nearbyFacilitiesBox == null) {
            return;
        }
        nearbyFacilitiesBox.getChildren().clear();
        if (currentFacilities.isEmpty()) {
            Label empty = new Label("Belum ada fasilitas pada penyaring ini.");
            empty.getStyleClass().add("caption-text");
            nearbyFacilitiesBox.getChildren().add(empty);
            if (nearbyListHintLabel != null) {
                nearbyListHintLabel.setText("0 lokasi");
            }
            return;
        }

        int limit = Math.min(6, currentFacilities.size());
        if (nearbyListHintLabel != null) {
            nearbyListHintLabel.setText(limit + " terdekat");
        }

        double uLat = mapService.getUserLatitude();
        double uLng = mapService.getUserLongitude();
        for (int i = 0; i < limit; i++) {
            Facility f = currentFacilities.get(i);
            double dist = DistanceCalculator.distanceMeters(uLat, uLng, f.getLatitude(), f.getLongitude());
            String distText = DistanceCalculator.formatDistance(dist);
            DataConfidence confidence = f.resolveDataConfidence();
            boolean profileMatch = !isAdmin
                    && userPreference != AccessibilityPreference.COMPANION
                    && f.matchesPreference(userPreference);

            VBox card = new VBox(3.0);
            card.getStyleClass().add("nearby-facility-item");
            card.setMaxWidth(Double.MAX_VALUE);
            card.setMinHeight(Region.USE_PREF_SIZE);
            card.setMaxHeight(Region.USE_PREF_SIZE);
            card.setFocusTraversable(true);
            card.setAccessibleRole(AccessibleRole.BUTTON);
            card.setAccessibleText(safe(f.getFacilityName()) + ", " + safe(f.getCategoryName())
                    + ", jarak " + distText + ", " + confidence.getDisplayLabel()
                    + (profileMatch ? ", sesuai profil Anda" : "")
                    + ". Tekan Enter untuk fokus di peta.");
            card.setOnMouseClicked(e -> focusFacility(f));
            card.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                    focusFacility(f);
                    e.consume();
                }
            });

            HBox header = new HBox(6.0);
            header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            String titlePrefix = profileMatch ? "★ " : "";
            Label nameLbl = new Label(titlePrefix + safe(f.getFacilityName()));
            nameLbl.getStyleClass().add("nearby-facility-title");
            nameLbl.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(nameLbl, Priority.ALWAYS);

            Label statusLbl = new Label(confidence == DataConfidence.VERIFIED ? "✓" : "◐");
            statusLbl.getStyleClass().addAll(
                    confidence == DataConfidence.VERIFIED ? "badge-available" : "badge-partial",
                    "nearby-badge-mini"
            );
            header.getChildren().addAll(nameLbl, statusLbl);

            String meta = safe(f.getCategoryName())
                    + (f.getCity() != null && !f.getCity().isBlank() ? " · " + f.getCity() : "")
                    + " · " + distText;
            Label metaLbl = new Label(meta);
            metaLbl.getStyleClass().add("caption-text");

            card.getChildren().addAll(header, metaLbl);
            nearbyFacilitiesBox.getChildren().add(card);
        }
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
        schematicMapView.setSelectedFacilityId(facility.getFacilityId());
        schematicMapView.centerCamera(facility.getLatitude(), facility.getLongitude(), false);
        if (leafletReady && !schematicMode) {
            execJs(String.format(Locale.US, "focusFacilityPin(%d, %.6f, %.6f)",
                    facility.getFacilityId(), facility.getLatitude(), facility.getLongitude()));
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
        execJs("setReduceMotion(" + displayManager.isReduceMotion() + ")");

        double uLat = mapService.getUserLatitude();
        double uLng = mapService.getUserLongitude();
        List<Map<String, Object>> facPayload = new ArrayList<>();
        for (Facility f : currentFacilities) {
            double dist = DistanceCalculator.distanceMeters(uLat, uLng, f.getLatitude(), f.getLongitude());
            DataConfidence conf = f.resolveDataConfidence();
            Map<String, Object> item = new HashMap<>();
            item.put("id", f.getFacilityId());
            item.put("name", safe(f.getFacilityName()));
            item.put("shortName", abbreviateLabel(f.getFacilityName()));
            item.put("category", safe(f.getCategoryName()));
            item.put("distance", DistanceCalculator.formatDistance(dist));
            item.put("verified", conf == DataConfidence.VERIFIED);
            item.put("confidenceLabel", conf.getBadgeText());
            item.put("features", summarizeAvailableFeatures(f));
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

    private static String abbreviateLabel(String name) {
        if (name == null || name.isBlank()) {
            return "Fasilitas";
        }
        String trimmed = name.trim();
        return trimmed.length() > 26 ? trimmed.substring(0, 25) + "…" : trimmed;
    }

    private static String summarizeAvailableFeatures(Facility facility) {
        if (facility == null || facility.getAccessibilityItems() == null) {
            return "";
        }
        List<String> available = new ArrayList<>();
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            if (item.getAvailability() == AvailabilityStatus.AVAILABLE
                    && item.getFeatureName() != null && !item.getFeatureName().isBlank()) {
                available.add("✓ " + item.getFeatureName());
                if (available.size() >= 3) {
                    break;
                }
            }
        }
        return available.isEmpty() ? "Fitur: Belum ada data" : String.join(" · ", available);
    }

    @FXML
    private void handleCityChanged() {
        String city = cityCombo.getValue();
        mapService.selectCityPreset(city);
        currentRouteCoords = List.of();
        activeRouteTarget = null;
        activeRouteTargetName = null;
        pendingCenterCoords = null;
        fitAreaOnNextLoad = true;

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
    private void handleProfileMatchToggle() {
        refreshData(lastSearchQuery);
    }

    @FXML
    private void handleRetryConnection() {
        refreshData(lastSearchQuery);
    }

    @FXML
    private void handleFitFacilities() {
        fitFacilitiesToCurrentArea();
    }

    private void fitFacilitiesToCurrentArea() {
        if (currentFacilities.isEmpty()) {
            handleRecenter();
            return;
        }
        String city = safe(mapService.getSelectedCity()).toLowerCase(Locale.ROOT);
        double uLat = mapService.getUserLatitude();
        double uLng = mapService.getUserLongitude();

        List<Facility> areaTargets = currentFacilities.stream()
                .filter(f -> (f.getCity() != null && f.getCity().toLowerCase(Locale.ROOT).contains(city))
                        || DistanceCalculator.distanceMeters(uLat, uLng, f.getLatitude(), f.getLongitude()) <= 25_000.0)
                .toList();

        List<Facility> targets = areaTargets.isEmpty() ? currentFacilities : areaTargets;
        schematicMapView.fitFacilities(targets);

        if (leafletReady && !schematicMode) {
            List<double[]> coords = new ArrayList<>();
            for (Facility f : targets) {
                coords.add(new double[]{f.getLatitude(), f.getLongitude()});
            }
            if (!areaTargets.isEmpty()) {
                coords.add(new double[]{uLat, uLng});
            }
            String json = GSON.toJson(coords);
            execJs("fitBoundsToCoords(" + GSON.toJson(json) + ")");
        }

        mapStatusLabel.setText(areaTargets.isEmpty()
                ? "Menampilkan seluruh " + targets.size() + " fasilitas di peta."
                : "Menampilkan " + targets.size() + " fasilitas di sekitar " + safe(mapService.getSelectedCity())
                        + " (total " + currentFacilities.size() + " fasilitas).");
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
            enableSchematicMode("Peta Skematik Ilustrasi Aktif");
        }
    }

    private void enableSchematicMode(String statusText) {
        schematicMode = true;
        mapWebView.setVisible(false);
        mapWebView.setManaged(false);
        switchMapModeBtn.setText("Mode OpenStreetMap");
        mapHintPill.setText("Peta Ilustrasi (bukan GPS) · Seret peta · Gulir zoom · Seret pin ◎");
        mapStatusLabel.setText(statusText);
        schematicMapView.setReduceMotion(displayManager.isReduceMotion());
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
            focusFacility(nearestFacility);
        }
    }

    private void syncDrawerFavoriteButton(Facility facility) {
        if (drawerFavoriteBtn == null) {
            return;
        }
        drawerFavoriteBtn.setVisible(!isAdmin);
        drawerFavoriteBtn.setManaged(!isAdmin);
        if (isAdmin || facility == null || bookmarkService == null) {
            return;
        }
        this.selectedFacilityBookmarked = false;
        drawerFavoriteBtn.setDisable(true);
        drawerFavoriteBtn.setText("☆  Simpan ke Favorit");
        final long targetId = facility.getFacilityId();
        bookmarkService.findMyBookmarkForFacilityAsync(targetId)
                .whenComplete((bmOpt, err) -> AsyncUiRunner.runOnUi(() -> {
                    if (selectedFacility == null || selectedFacility.getFacilityId() != targetId) {
                        return;
                    }
                    drawerFavoriteBtn.setDisable(false);
                    boolean saved = err == null && bmOpt != null && bmOpt.isPresent();
                    this.selectedFacilityBookmarked = saved;
                    drawerFavoriteBtn.setText(saved ? "★  Tersimpan di Favorit" : "☆  Simpan ke Favorit");
                }));
    }

    @FXML
    private void handleToggleDrawerFavorite() {
        if (isAdmin || selectedFacility == null || bookmarkService == null || drawerFavoriteBtn == null) {
            return;
        }
        final Facility target = selectedFacility;
        final boolean removing = selectedFacilityBookmarked;
        drawerFavoriteBtn.setDisable(true);
        if (removing) {
            bookmarkService.removeBookmarkAsync(target.getFacilityId())
                    .whenComplete((v, err) -> AsyncUiRunner.runOnUi(() -> {
                        boolean stillSelected = selectedFacility != null
                                && selectedFacility.getFacilityId() == target.getFacilityId();
                        if (stillSelected) {
                            drawerFavoriteBtn.setDisable(false);
                        }
                        if (err != null) {
                            mapStatusLabel.setText("×  Gagal menghapus favorit.");
                            return;
                        }
                        if (stillSelected) {
                            selectedFacilityBookmarked = false;
                            drawerFavoriteBtn.setText("☆  Simpan ke Favorit");
                        }
                        mapStatusLabel.setText("✓  " + safe(target.getFacilityName()) + " dihapus dari favorit.");
                    }));
        } else {
            bookmarkService.saveOrUpdateBookmarkAsync(target.getFacilityId(), "")
                    .whenComplete((saved, err) -> AsyncUiRunner.runOnUi(() -> {
                        boolean stillSelected = selectedFacility != null
                                && selectedFacility.getFacilityId() == target.getFacilityId();
                        if (stillSelected) {
                            drawerFavoriteBtn.setDisable(false);
                        }
                        if (err != null) {
                            mapStatusLabel.setText("×  Gagal menyimpan favorit.");
                            return;
                        }
                        if (stillSelected) {
                            selectedFacilityBookmarked = true;
                            drawerFavoriteBtn.setText("★  Tersimpan di Favorit");
                        }
                        mapStatusLabel.setText("✓  " + safe(target.getFacilityName()) + " disimpan ke Fasilitas Favorit.");
                    }));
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
        hideActiveFeaturePopover();
        facilityDrawer.setVisible(false);
        facilityDrawer.setManaged(false);
        presenceDrawer.setVisible(false);
        presenceDrawer.setManaged(false);
        schematicMapView.setSelectedFacilityId(null);
        if (leafletReady && !schematicMode) {
            execJs("clearSelectedFacility()");
        }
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
                    String modeStr = route.liveOsrmRoute() ? "Rute Pejalan Kaki (OSRM)" : "Estimasi Garis Lurus";
                    mapStatusLabel.setText("✓  " + modeStr + " ke " + targetName + ": " + distStr);
                    routeSummaryLabel.setText("⌖  " + modeStr + " ke " + targetName + " (" + distStr
                            + ") · Belum menjamin bebas tangga.");

                    schematicMapView.setRouteCoords(route.coordinates());
                    if (leafletReady && !schematicMode) {
                        String json = GSON.toJson(route.coordinates());
                        execJs("drawRoute(" + GSON.toJson(json) + ")");
                    }
                }));
    }

    private void openFacilityDrawer(Facility facility) {
        this.selectedFacility = facility;
        schematicMapView.setSelectedFacilityId(facility.getFacilityId());
        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                facility.getLatitude(), facility.getLongitude());

        drawerFacilityTitle.setText(safe(facility.getFacilityName()));
        DataConfidence confidence = facility.resolveDataConfidence();
        int totalItems = Math.max(1, facility.getAccessibilityItems().size());
        int confirmed = facility.getConfirmedFeatureCount();
        if (drawerFacilityStatus != null) {
            drawerFacilityStatus.setText(confidence.getBadgeText() + " (" + confirmed + "/" + totalItems + " fitur)");
            drawerFacilityStatus.getStyleClass().removeAll("badge-available", "badge-partial", "badge-unknown");
            drawerFacilityStatus.getStyleClass().add(confidence == DataConfidence.VERIFIED ? "badge-available"
                    : (confidence == DataConfidence.PARTIAL ? "badge-partial" : "badge-unknown"));
        }
        if (drawerFacilityVerifiedDate != null) {
            drawerFacilityVerifiedDate.setText(facility.getFormattedLastVerified());
        }
        drawerFacilityMeta.setText(safe(facility.getCategoryName()) + " · " + DistanceCalculator.formatDistance(dist));
        drawerFacilityCoords.setText(String.format(Locale.US, "⌖  %.4f, %.4f",
                facility.getLatitude(), facility.getLongitude()));
        CoordinateAccuracy accuracy = facility.getCoordinateAccuracy();
        if (drawerFacilityCoordAccuracy != null) {
            drawerFacilityCoordAccuracy.setText(accuracy.getBadgeText());
        }
        if (drawerRouteBtn != null) {
            boolean approx = accuracy == CoordinateAccuracy.APPROX_CITY;
            drawerRouteBtn.setDisable(approx);
            drawerRouteBtn.setText(approx
                    ? "Rute dinonaktifkan (koordinat perkiraan)"
                    : "Lihat Rute Pejalan Kaki");
        }
        syncDrawerFavoriteButton(facility);

        hideActiveFeaturePopover();
        drawerFeaturesBox.getChildren().clear();
        List<FacilityAccessibility> items = facility.getAccessibilityItems();
        for (int i = 0; i < items.size(); i++) {
            FacilityAccessibility item = items.get(i);
            boolean isLast = (i == items.size() - 1);
            drawerFeaturesBox.getChildren().add(buildDrawerFeatureRow(item, isLast));
        }

        presenceDrawer.setVisible(false);
        presenceDrawer.setManaged(false);
        slideInNode(facilityDrawer);
    }

    private HBox buildDrawerFeatureRow(FacilityAccessibility item, boolean isLast) {
        String featureName = safe(item.getFeatureName());
        AvailabilityStatus status = item.getAvailability() != null
                ? item.getAvailability() : AvailabilityStatus.UNKNOWN;

        HBox row = new HBox(10.0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("drawer-feature-row");
        if (isLast) {
            row.getStyleClass().add("drawer-feature-row-last");
        }

        StackPane iconBadge = FeatureIconFactory.createBadgeIcon(item.getFeatureCode(), featureName);
        iconBadge.setMinSize(28.0, 28.0);
        iconBadge.setPrefSize(28.0, 28.0);
        iconBadge.setMaxSize(28.0, 28.0);

        Label nameLabel = new Label(featureName);
        nameLabel.getStyleClass().add("drawer-feature-name");
        nameLabel.setMinWidth(0.0);
        nameLabel.setMaxWidth(Double.MAX_VALUE);
        nameLabel.setWrapText(true);
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        Button statusBtn = new Button(resolveStatusSymbol(status));
        statusBtn.setMinSize(26.0, 26.0);
        statusBtn.setPrefSize(26.0, 26.0);
        statusBtn.setMaxSize(26.0, 26.0);
        statusBtn.getStyleClass().addAll("status-dot-btn", resolveStatusDotClass(status));
        statusBtn.setAccessibleText(featureName + ": " + resolveStatusTitle(status)
                + ". Arahkan atau tekan untuk melihat keterangan lengkap.");
        statusBtn.setOnAction(e -> {
            e.consume();
            handleClickFeaturePopover(row, statusBtn, item, status);
        });
        statusBtn.hoverProperty().addListener((obs, wasHovered, isHovered) -> {
            if (isHovered) {
                scheduleHoverShow(row, statusBtn, item, status);
            } else {
                scheduleHoverHide(statusBtn);
            }
        });

        row.getChildren().addAll(iconBadge, nameLabel, statusBtn);
        return row;
    }

    private void scheduleHoverShow(HBox row, Button anchorBtn,
                                   FacilityAccessibility item, AvailabilityStatus status) {
        cancelHoverHideTimer();
        if (activeFeaturePopover != null && activeFeaturePopover.isShowing()
                && activeFeatureDotBtn == anchorBtn) {
            return;
        }
        cancelHoverShowTimer();
        PauseTransition delay = new PauseTransition(Duration.millis(80));
        delay.setOnFinished(ev -> {
            if (anchorBtn.isHover() && facilityDrawer != null && facilityDrawer.isVisible()) {
                showFeaturePopover(row, anchorBtn, item, status, false);
            }
        });
        this.hoverShowTimer = delay;
        delay.play();
    }

    private void scheduleHoverHide(Button anchorBtn) {
        cancelHoverShowTimer();
        if (activeFeaturePopoverPinned) {
            return;
        }
        if (activeFeaturePopover == null || !activeFeaturePopover.isShowing()
                || (anchorBtn != null && activeFeatureDotBtn != anchorBtn)) {
            return;
        }
        cancelHoverHideTimer();
        PauseTransition delay = new PauseTransition(Duration.millis(100));
        delay.setOnFinished(ev -> {
            if (!activeFeaturePopoverPinned && (anchorBtn == null || !anchorBtn.isHover())) {
                hideActiveFeaturePopover();
            }
        });
        this.hoverHideTimer = delay;
        delay.play();
    }

    private void cancelHoverShowTimer() {
        if (hoverShowTimer != null) {
            hoverShowTimer.stop();
            hoverShowTimer = null;
        }
    }

    private void cancelHoverHideTimer() {
        if (hoverHideTimer != null) {
            hoverHideTimer.stop();
            hoverHideTimer = null;
        }
    }

    private void handleClickFeaturePopover(HBox row, Button anchorBtn,
                                           FacilityAccessibility item, AvailabilityStatus status) {
        cancelHoverShowTimer();
        cancelHoverHideTimer();
        boolean sameTargetOpen = activeFeaturePopover != null
                && activeFeaturePopover.isShowing()
                && activeFeatureDotBtn == anchorBtn;
        if (sameTargetOpen) {
            if (activeFeaturePopoverPinned) {
                hideActiveFeaturePopover();
            } else {
                activeFeaturePopoverPinned = true;
                activeFeaturePopover.setAutoHide(true);
            }
            return;
        }
        boolean justAutoHidPinnedSameTarget = lastPopoverAnchorBtn == anchorBtn
                && lastPopoverWasPinned
                && (System.currentTimeMillis() - lastPopoverHiddenAtMs) < 250L;
        if (justAutoHidPinnedSameTarget) {
            lastPopoverAnchorBtn = null;
            return;
        }
        showFeaturePopover(row, anchorBtn, item, status, true);
    }

    private void showFeaturePopover(HBox row, Button anchorBtn,
                                    FacilityAccessibility item, AvailabilityStatus status,
                                    boolean pinned) {
        hideActiveFeaturePopover();
        if (anchorBtn == null || anchorBtn.getScene() == null || anchorBtn.getScene().getWindow() == null) {
            return;
        }
        Window owner = anchorBtn.getScene().getWindow();
        Bounds anchorBounds = anchorBtn.localToScreen(anchorBtn.getBoundsInLocal());
        if (anchorBounds == null) {
            return;
        }

        String featureName = safe(item.getFeatureName());
        String statusTitle = resolveStatusTitle(status);
        String detailText = buildFeatureStatusDescription(featureName, status, item.getNotes());

        Label dot = new Label(resolveStatusSymbol(status));
        dot.getStyleClass().addAll("feature-popover-dot", resolvePopoverDotClass(status));

        Label titleLabel = new Label(statusTitle);
        titleLabel.getStyleClass().add("feature-popover-title");

        HBox header = new HBox(7.0, dot, titleLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        Label bodyLabel = new Label(detailText);
        bodyLabel.getStyleClass().add("feature-popover-body");
        bodyLabel.setWrapText(true);
        bodyLabel.setMaxWidth(214.0);

        VBox card = new VBox(5.0, header, bodyLabel);
        card.getStyleClass().add("feature-popover-card");
        card.setMaxWidth(240.0);

        Polygon caret = new Polygon(0.0, 0.0, 12.0, 0.0, 6.0, 6.0);
        caret.getStyleClass().add("feature-popover-caret");
        HBox caretBar = new HBox(caret);
        caretBar.setAlignment(Pos.CENTER_RIGHT);
        caretBar.setPadding(new Insets(0, 14, 0, 0));

        VBox container = new VBox(0.0, card, caretBar);
        container.setFillWidth(true);
        container.setMouseTransparent(true);
        if (getClass().getResource("/css/theme.css") != null) {
            container.getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        }
        if (displayManager != null) {
            displayManager.applyToRoot(container);
        }

        Popup popup = new Popup();
        popup.setAutoHide(pinned);
        popup.setHideOnEscape(true);
        popup.setAutoFix(false);
        popup.setConsumeAutoHidingEvents(false);
        popup.getContent().add(container);

        row.getStyleClass().add("drawer-feature-row-active");
        anchorBtn.getStyleClass().add("status-dot-active");
        this.activeFeaturePopover = popup;
        this.activeFeatureRow = row;
        this.activeFeatureDotBtn = anchorBtn;
        this.activeFeaturePopoverPinned = pinned;

        popup.setOnHidden(e -> {
            row.getStyleClass().remove("drawer-feature-row-active");
            anchorBtn.getStyleClass().remove("status-dot-active");
            if (activeFeaturePopover == popup) {
                lastPopoverAnchorBtn = anchorBtn;
                lastPopoverWasPinned = activeFeaturePopoverPinned;
                lastPopoverHiddenAtMs = System.currentTimeMillis();
                activeFeaturePopover = null;
                activeFeatureRow = null;
                activeFeatureDotBtn = null;
                activeFeaturePopoverPinned = false;
            }
        });

        // Show strictly above and away from the cursor first so the popup never steals hover on frame 0
        popup.show(owner, anchorBounds.getMinX() - 260.0, anchorBounds.getMinY() - 180.0);
        double cardW = container.getWidth() > 0 ? container.getWidth() : container.prefWidth(-1);
        double cardH = container.getHeight() > 0 ? container.getHeight() : container.prefHeight(cardW);
        double popupH = Math.max(cardH, popup.getHeight());
        Bounds shownBounds = container.localToScreen(container.getBoundsInLocal());
        double shadowPadX = shownBounds != null ? shownBounds.getMinX() - popup.getX() : 0.0;
        double shadowPadY = shownBounds != null ? shownBounds.getMinY() - popup.getY() : 0.0;

        Rectangle2D screenBounds = Screen.getScreensForRectangle(
                anchorBounds.getMinX(), anchorBounds.getMinY(), 1, 1)
                .stream()
                .findFirst()
                .map(Screen::getVisualBounds)
                .orElse(Screen.getPrimary().getVisualBounds());

        double anchorCenterX = anchorBounds.getMinX() + (anchorBounds.getWidth() / 2.0);
        double desiredCardX = anchorBounds.getMaxX() + 6.0 - cardW;
        desiredCardX = Math.max(screenBounds.getMinX() + 10.0,
                Math.min(desiredCardX, screenBounds.getMaxX() - cardW - 10.0));

        // Keep entire popup window (including drop-shadow bounds) clear of statusBtn to prevent hover flicker
        double desiredCardY = anchorBounds.getMinY() - cardH - 6.0;
        double popupY = Math.min(desiredCardY - shadowPadY, anchorBounds.getMinY() - popupH - 2.0);
        if (popupY < screenBounds.getMinY() + 8.0) {
            caret.setRotate(180.0);
            container.getChildren().setAll(caretBar, card);
            desiredCardY = anchorBounds.getMaxY() + 6.0;
            popupY = Math.max(desiredCardY - shadowPadY, anchorBounds.getMaxY() + 2.0);
        }

        double caretRightPad = Math.max(8.0, Math.min(cardW - 20.0,
                (desiredCardX + cardW) - anchorCenterX - 6.0));
        caretBar.setPadding(new Insets(0, caretRightPad, 0, 0));

        popup.setX(desiredCardX - shadowPadX);
        popup.setY(popupY);

        if (displayManager == null || !displayManager.isReduceMotion()) {
            container.setOpacity(0.0);
            FadeTransition fade = new FadeTransition(Duration.millis(140), container);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.play();
        }
    }

    private void hideActiveFeaturePopover() {
        cancelHoverShowTimer();
        cancelHoverHideTimer();
        if (activeFeaturePopover != null) {
            activeFeaturePopover.hide();
        }
        if (activeFeatureRow != null) {
            activeFeatureRow.getStyleClass().remove("drawer-feature-row-active");
            activeFeatureRow = null;
        }
        if (activeFeatureDotBtn != null) {
            activeFeatureDotBtn.getStyleClass().remove("status-dot-active");
            activeFeatureDotBtn = null;
        }
        activeFeaturePopover = null;
        activeFeaturePopoverPinned = false;
    }

    private static String resolveStatusSymbol(AvailabilityStatus status) {
        if (status == AvailabilityStatus.AVAILABLE) {
            return "✓";
        }
        if (status == AvailabilityStatus.UNAVAILABLE) {
            return "×";
        }
        return "?";
    }

    private static String resolveStatusTitle(AvailabilityStatus status) {
        if (status == AvailabilityStatus.AVAILABLE) {
            return "Tersedia";
        }
        if (status == AvailabilityStatus.UNAVAILABLE) {
            return "Tidak tersedia";
        }
        return "Belum ada data";
    }

    private static String resolveStatusDotClass(AvailabilityStatus status) {
        if (status == AvailabilityStatus.AVAILABLE) {
            return "status-dot-available";
        }
        if (status == AvailabilityStatus.UNAVAILABLE) {
            return "status-dot-unavailable";
        }
        return "status-dot-unknown";
    }

    private static String resolvePopoverDotClass(AvailabilityStatus status) {
        if (status == AvailabilityStatus.AVAILABLE) {
            return "feature-popover-dot-available";
        }
        if (status == AvailabilityStatus.UNAVAILABLE) {
            return "feature-popover-dot-unavailable";
        }
        return "feature-popover-dot-unknown";
    }

    public static String buildFeatureStatusDescription(String featureName,
                                                       AvailabilityStatus status,
                                                       String notes) {
        if (notes != null && !notes.isBlank()) {
            return notes.trim();
        }
        String label = (featureName != null && !featureName.isBlank())
                ? featureName.trim()
                : "fitur ini";
        if (status == AvailabilityStatus.AVAILABLE) {
            return "Fasilitas " + label + " tersedia dan terverifikasi di lokasi ini.";
        }
        if (status == AvailabilityStatus.UNAVAILABLE) {
            return "Fasilitas " + label + " tidak tersedia di lokasi ini.";
        }
        return "Ketersediaan " + label + " belum terverifikasi di lokasi ini.";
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
        drawerPresenceCoords.setText(String.format(Locale.US, "≈  %.3f, %.3f (±100 m)",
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
        if (displayManager != null && displayManager.isReduceMotion()) {
            drawer.setTranslateX(0.0);
            return;
        }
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
