package com.aksessetara.controller;

import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.DataConfidence;
import com.aksessetara.model.Facility;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.util.DistanceCalculator;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Interactive world-coordinate schematic map renderer supporting mouse drag-pan,
 * scroll-wheel zoom, direct user-pin dragging, hover speech-bubble tooltips, and radar animation.
 */
public class SchematicMapView {

    public static final double BASE_SCALE = 21500.0;
    private static final double MIN_ZOOM = 0.05;
    private static final double MAX_ZOOM = 3.50;
    private static final double GRID_STEP_DEG = 0.0042;

    private final Pane hostPane;
    private final Canvas canvas;
    private final Timeline pulseTimer;
    private final Text textMeasurer = new Text();

    private double cameraLat;
    private double cameraLng;
    private double userLat;
    private double userLng;
    private double zoom = 1.0;
    private double pulsePhase = 0.0;
    private String cityName = "Jakarta Pusat";

    private boolean showFacilities = true;
    private boolean showPresence = true;
    private boolean moveLocationMode = false;
    private boolean reduceMotion = false;

    private List<Facility> facilities = List.of();
    private List<PresencePoint> presencePoints = List.of();
    private List<double[]> routeCoords = List.of();

    private final Map<Long, double[]> screenFacilityCoords = new HashMap<>();
    private final Map<String, double[]> screenPresenceCoords = new HashMap<>();

    private Long hoveredFacilityId;
    private Long selectedFacilityId;
    private String hoveredPresenceId;
    private boolean hoveringUserPin;

    private boolean draggingPan;
    private boolean draggingUserPin;
    private boolean pointerMovedDuringPress;
    private double dragStartX;
    private double dragStartY;
    private double dragStartCameraLat;
    private double dragStartCameraLng;
    private double pointerX = -1;
    private double pointerY = -1;

    private Consumer<Facility> onFacilityClicked;
    private Consumer<PresencePoint> onPresenceClicked;
    private BiConsumer<Double, Double> onUserLocationMoved;

    public SchematicMapView(Pane hostPane, Canvas canvas, double initialLat, double initialLng) {
        this.hostPane = hostPane;
        this.canvas = canvas;
        this.cameraLat = initialLat;
        this.cameraLng = initialLng;
        this.userLat = initialLat;
        this.userLng = initialLng;

        this.hostPane.setMinSize(0.0, 0.0);
        this.hostPane.layoutBoundsProperty().addListener((obs, oldBounds, newBounds) -> {
            double w = Math.max(0.0, newBounds.getWidth());
            double h = Math.max(0.0, newBounds.getHeight());
            if (Math.abs(canvas.getWidth() - w) > 0.5 || Math.abs(canvas.getHeight() - h) > 0.5) {
                canvas.setWidth(w);
                canvas.setHeight(h);
                render();
            }
        });

        this.pulseTimer = new Timeline(new KeyFrame(Duration.millis(45), e -> {
            if (!hostPane.isVisible() || hostPane.getScene() == null) {
                stopPulseTimer();
                return;
            }
            pulsePhase = (pulsePhase + 0.045) % 1.0;
            render();
        }));
        this.pulseTimer.setCycleCount(Animation.INDEFINITE);

        this.hostPane.visibleProperty().addListener((obs, wasVisible, isVisible) -> updateAnimationState());
        this.hostPane.sceneProperty().addListener((obs, oldScene, newScene) -> updateAnimationState());
        attachInputHandlers();
    }

    public void setCallbacks(Consumer<Facility> onFacilityClicked,
                             Consumer<PresencePoint> onPresenceClicked,
                             BiConsumer<Double, Double> onUserLocationMoved) {
        this.onFacilityClicked = onFacilityClicked;
        this.onPresenceClicked = onPresenceClicked;
        this.onUserLocationMoved = onUserLocationMoved;
    }

    public void setActive(boolean active) {
        hostPane.setVisible(active);
        hostPane.setManaged(active);
        updateAnimationState();
        if (active) {
            canvas.setWidth(Math.max(0.0, hostPane.getWidth()));
            canvas.setHeight(Math.max(0.0, hostPane.getHeight()));
            render();
        }
    }

    private void stopPulseTimer() {
        pulseTimer.stop();
    }

    public void setReduceMotion(boolean reduceMotion) {
        this.reduceMotion = reduceMotion;
        if (reduceMotion) {
            pulsePhase = 0.0;
        }
        updateAnimationState();
        render();
    }

    private void updateAnimationState() {
        if (!reduceMotion && hostPane.isVisible() && hostPane.getScene() != null) {
            if (pulseTimer.getStatus() != Animation.Status.RUNNING) {
                pulseTimer.play();
            }
        } else {
            pulseTimer.stop();
        }
    }

    public void setData(List<Facility> facilities,
                        List<PresencePoint> presencePoints,
                        double userLat,
                        double userLng,
                        String cityName) {
        this.facilities = facilities != null ? facilities : List.of();
        this.presencePoints = presencePoints != null ? presencePoints : List.of();
        this.userLat = userLat;
        this.userLng = userLng;
        if (cityName != null && !cityName.isBlank()) {
            this.cityName = cityName;
        }
        render();
    }

    public void setLayerVisibility(boolean showFacilities, boolean showPresence) {
        this.showFacilities = showFacilities;
        this.showPresence = showPresence;
        render();
    }

    public void setRouteCoords(List<double[]> routeCoords) {
        this.routeCoords = routeCoords != null ? routeCoords : List.of();
        render();
    }

    public void setMoveLocationMode(boolean active) {
        this.moveLocationMode = active;
        canvas.setCursor(active ? Cursor.CROSSHAIR : Cursor.OPEN_HAND);
        render();
    }

    public void setSelectedFacilityId(Long facilityId) {
        this.selectedFacilityId = facilityId;
        render();
    }

    public void fitFacilities(List<Facility> targets) {
        if (targets == null || targets.isEmpty()) {
            centerCamera(userLat, userLng, true);
            return;
        }
        double minLat = Double.MAX_VALUE;
        double maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE;
        double maxLng = -Double.MAX_VALUE;
        int validCount = 0;
        for (Facility f : targets) {
            if (f == null || Double.isNaN(f.getLatitude()) || Double.isNaN(f.getLongitude())) {
                continue;
            }
            minLat = Math.min(minLat, f.getLatitude());
            maxLat = Math.max(maxLat, f.getLatitude());
            minLng = Math.min(minLng, f.getLongitude());
            maxLng = Math.max(maxLng, f.getLongitude());
            validCount++;
        }
        if (validCount == 0) {
            centerCamera(userLat, userLng, true);
            return;
        }
        this.cameraLat = (minLat + maxLat) / 2.0;
        this.cameraLng = (minLng + maxLng) / 2.0;

        double w = Math.max(420.0, canvas.getWidth());
        double h = Math.max(320.0, canvas.getHeight());
        double spanLat = Math.max(0.012, (maxLat - minLat) * 1.35);
        double spanLng = Math.max(0.012, (maxLng - minLng) * 1.35);
        double neededScale = Math.min(h / spanLat, w / spanLng);
        this.zoom = clampZoom(neededScale / BASE_SCALE);
        render();
    }

    public void centerCamera(double lat, double lng, boolean resetZoom) {
        this.cameraLat = lat;
        this.cameraLng = lng;
        if (resetZoom) {
            this.zoom = 1.0;
        }
        render();
    }

    public void zoomBy(double delta) {
        this.zoom = clampZoom(this.zoom + delta);
        render();
    }

    public double getZoom() {
        return zoom;
    }

    public static double[] project(double lat, double lng,
                                   double camLat, double camLng,
                                   double width, double height, double scale) {
        double x = width / 2.0 + (lng - camLng) * scale;
        double y = height / 2.0 - (lat - camLat) * scale;
        return new double[]{x, y};
    }

    public static double[] unproject(double screenX, double screenY,
                                     double camLat, double camLng,
                                     double width, double height, double scale) {
        double lat = camLat - (screenY - height / 2.0) / scale;
        double lng = camLng + (screenX - width / 2.0) / scale;
        return new double[]{lat, lng};
    }

    private static double clampZoom(double value) {
        return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, value));
    }

    private void attachInputHandlers() {
        canvas.setCursor(Cursor.OPEN_HAND);

        canvas.addEventHandler(MouseEvent.MOUSE_MOVED, e -> {
            pointerX = e.getX();
            pointerY = e.getY();
            updateHoverTargets(e.getX(), e.getY());
            render();
        });

        canvas.addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            pointerX = -1;
            pointerY = -1;
            hoveredFacilityId = null;
            hoveredPresenceId = null;
            hoveringUserPin = false;
            render();
        });

        canvas.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            pointerX = e.getX();
            pointerY = e.getY();
            dragStartX = e.getX();
            dragStartY = e.getY();
            dragStartCameraLat = cameraLat;
            dragStartCameraLng = cameraLng;
            pointerMovedDuringPress = false;

            if (!moveLocationMode && isPointNearUserPin(e.getX(), e.getY())) {
                draggingUserPin = true;
                draggingPan = false;
                canvas.setCursor(Cursor.CLOSED_HAND);
            } else if (!moveLocationMode) {
                draggingPan = true;
                draggingUserPin = false;
                canvas.setCursor(Cursor.CLOSED_HAND);
            }
        });

        canvas.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            pointerX = e.getX();
            pointerY = e.getY();
            double dx = e.getX() - dragStartX;
            double dy = e.getY() - dragStartY;
            if (Math.hypot(dx, dy) > 4.0) {
                pointerMovedDuringPress = true;
            }

            double scale = BASE_SCALE * zoom;
            if (draggingUserPin) {
                render();
            } else if (draggingPan) {
                cameraLng = dragStartCameraLng - dx / scale;
                cameraLat = dragStartCameraLat + dy / scale;
                render();
            }
        });

        canvas.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> {
            double w = canvas.getWidth();
            double h = canvas.getHeight();
            double scale = BASE_SCALE * zoom;

            if (draggingUserPin) {
                draggingUserPin = false;
                if (pointerMovedDuringPress && onUserLocationMoved != null && w > 0 && h > 0) {
                    double[] world = unproject(e.getX(), e.getY(), cameraLat, cameraLng, w, h, scale);
                    this.userLat = world[0];
                    this.userLng = world[1];
                    onUserLocationMoved.accept(world[0], world[1]);
                }
                updateHoverTargets(e.getX(), e.getY());
                render();
                return;
            }

            draggingPan = false;
            if (!pointerMovedDuringPress) {
                handleSingleClick(e.getX(), e.getY(), w, h, scale);
            }
            updateHoverTargets(e.getX(), e.getY());
            render();
        });

        canvas.addEventHandler(ScrollEvent.SCROLL, e -> {
            if (Math.abs(e.getDeltaY()) < 0.1) {
                return;
            }
            double w = canvas.getWidth();
            double h = canvas.getHeight();
            double oldScale = BASE_SCALE * zoom;
            double[] focusWorld = unproject(e.getX(), e.getY(), cameraLat, cameraLng, w, h, oldScale);

            double factor = e.getDeltaY() > 0 ? 1.14 : (1.0 / 1.14);
            zoom = clampZoom(zoom * factor);
            double newScale = BASE_SCALE * zoom;

            // Keep the world coordinate under the cursor stationary while zooming
            cameraLng = focusWorld[1] - (e.getX() - w / 2.0) / newScale;
            cameraLat = focusWorld[0] + (e.getY() - h / 2.0) / newScale;
            render();
            e.consume();
        });
    }

    private void handleSingleClick(double x, double y, double w, double h, double scale) {
        if (moveLocationMode && w > 0 && h > 0) {
            double[] world = unproject(x, y, cameraLat, cameraLng, w, h, scale);
            this.userLat = world[0];
            this.userLng = world[1];
            if (onUserLocationMoved != null) {
                onUserLocationMoved.accept(world[0], world[1]);
            }
            return;
        }

        if (showPresence) {
            for (Map.Entry<String, double[]> entry : screenPresenceCoords.entrySet()) {
                if (Math.hypot(x - entry.getValue()[0], y - entry.getValue()[1]) <= 24.0) {
                    presencePoints.stream()
                            .filter(p -> entry.getKey().equals(p.getPresenceIdHash()))
                            .findFirst()
                            .ifPresent(p -> {
                                if (onPresenceClicked != null) onPresenceClicked.accept(p);
                            });
                    return;
                }
            }
        }

        if (showFacilities) {
            for (Map.Entry<Long, double[]> entry : screenFacilityCoords.entrySet()) {
                if (Math.hypot(x - entry.getValue()[0], y - (entry.getValue()[1] - 14.0)) <= 22.0) {
                    facilities.stream()
                            .filter(f -> f.getFacilityId() == entry.getKey())
                            .findFirst()
                            .ifPresent(f -> {
                                if (onFacilityClicked != null) onFacilityClicked.accept(f);
                            });
                    return;
                }
            }
        }
    }

    private boolean isPointNearUserPin(double x, double y) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 0 || h <= 0) {
            return false;
        }
        double[] userPt = project(userLat, userLng, cameraLat, cameraLng, w, h, BASE_SCALE * zoom);
        return Math.hypot(x - userPt[0], y - userPt[1]) <= 22.0;
    }

    private void updateHoverTargets(double x, double y) {
        hoveredFacilityId = null;
        hoveredPresenceId = null;
        hoveringUserPin = false;

        if (moveLocationMode) {
            canvas.setCursor(Cursor.CROSSHAIR);
            return;
        }

        if (isPointNearUserPin(x, y)) {
            hoveringUserPin = true;
            canvas.setCursor(Cursor.HAND);
            return;
        }

        if (showPresence) {
            for (Map.Entry<String, double[]> entry : screenPresenceCoords.entrySet()) {
                if (Math.hypot(x - entry.getValue()[0], y - entry.getValue()[1]) <= 24.0) {
                    hoveredPresenceId = entry.getKey();
                    canvas.setCursor(Cursor.HAND);
                    return;
                }
            }
        }

        if (showFacilities) {
            for (Map.Entry<Long, double[]> entry : screenFacilityCoords.entrySet()) {
                if (Math.hypot(x - entry.getValue()[0], y - (entry.getValue()[1] - 14.0)) <= 22.0) {
                    hoveredFacilityId = entry.getKey();
                    canvas.setCursor(Cursor.HAND);
                    return;
                }
            }
        }

        canvas.setCursor(Cursor.OPEN_HAND);
    }

    public void render() {
        if (!hostPane.isVisible()) {
            return;
        }
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (w <= 2.0 || h <= 2.0) {
            return;
        }

        GraphicsContext gc = canvas.getGraphicsContext2D();
        double scale = BASE_SCALE * zoom;

        // Warm illustrated paper base
        gc.setFill(Color.web("#F3EEDC"));
        gc.fillRect(0, 0, w, h);

        drawWorldNeighborhoodBlocks(gc, w, h, scale);
        drawWorldParksAndWater(gc, w, h, scale);
        drawWorldAvenues(gc, w, h, scale);
        drawWalkingRoute(gc, w, h, scale);
        drawFacilityPins(gc, w, h, scale);
        drawPresencePins(gc, w, h, scale);
        drawUserPinAndMovePreview(gc, w, h, scale);
        drawHoverTooltip(gc, w, h);
        drawScaleBar(gc, h, scale);
        drawIllustrationBadge(gc);
    }

    private void drawIllustrationBadge(GraphicsContext gc) {
        String label = "Peta Skematik Ilustrasi (bukan GPS)";
        double tw = computeTextWidth(label, 11.0, true) + 18.0;
        gc.setFill(Color.rgb(255, 255, 255, 0.92));
        gc.fillRoundRect(14, 14, tw, 24, 12, 12);
        gc.setStroke(Color.rgb(0, 16, 91, 0.22));
        gc.setLineWidth(1.0);
        gc.strokeRoundRect(14, 14, tw, 24, 12, 12);
        gc.setFill(Color.web("#00105B"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11.0));
        gc.fillText(label, 23, 30);
    }

    private void drawWorldNeighborhoodBlocks(GraphicsContext gc, double w, double h, double scale) {
        double cellPx = GRID_STEP_DEG * scale;
        if (cellPx < 14.0) {
            // Skip dense city-block grid when zoomed out to metropolitan/regional view
            return;
        }
        double[] topLeft = unproject(0, 0, cameraLat, cameraLng, w, h, scale);
        double[] bottomRight = unproject(w, h, cameraLat, cameraLng, w, h, scale);

        double minLat = Math.floor(bottomRight[0] / GRID_STEP_DEG) * GRID_STEP_DEG;
        double maxLat = Math.ceil(topLeft[0] / GRID_STEP_DEG) * GRID_STEP_DEG;
        double minLng = Math.floor(topLeft[1] / GRID_STEP_DEG) * GRID_STEP_DEG;
        double maxLng = Math.ceil(bottomRight[1] / GRID_STEP_DEG) * GRID_STEP_DEG;

        double pad = Math.max(4.0, cellPx * 0.12);
        double blockSize = Math.max(12.0, cellPx - pad * 2.0);
        double arc = Math.min(18.0, blockSize * 0.24);

        for (double lat = minLat; lat <= maxLat; lat += GRID_STEP_DEG) {
            long latIdx = Math.round(lat / GRID_STEP_DEG);
            for (double lng = minLng; lng <= maxLng; lng += GRID_STEP_DEG) {
                long lngIdx = Math.round(lng / GRID_STEP_DEG);
                double[] pt = project(lat, lng, cameraLat, cameraLng, w, h, scale);
                double bx = pt[0] + pad;
                double by = pt[1] - cellPx + pad;

                boolean parkTile = Math.floorMod(latIdx * 7 + lngIdx * 13, 11) == 0;
                if (parkTile) {
                    gc.setFill(Color.web("#DCE9D5"));
                    gc.fillRoundRect(bx, by, blockSize, blockSize, arc + 6, arc + 6);
                    // Cute illustrated trees inside neighborhood pocket parks
                    gc.setFill(Color.web("#BBD3B1"));
                    double r = Math.max(5.0, blockSize * 0.16);
                    gc.fillOval(bx + blockSize * 0.22, by + blockSize * 0.24, r, r);
                    gc.fillOval(bx + blockSize * 0.54, by + blockSize * 0.48, r * 1.15, r * 1.15);
                    gc.fillOval(bx + blockSize * 0.30, by + blockSize * 0.58, r * 0.85, r * 0.85);
                } else {
                    gc.setFill(Color.web("#E6E0CB"));
                    gc.fillRoundRect(bx, by, blockSize, blockSize, arc, arc);
                    if (blockSize > 34.0) {
                        gc.setFill(Color.web("#ECE7D5"));
                        gc.fillRoundRect(bx + 5, by + 5, blockSize * 0.44, blockSize * 0.38, arc * 0.6, arc * 0.6);
                    }
                }
            }
        }
    }

    private void drawWorldParksAndWater(GraphicsContext gc, double w, double h, double scale) {
        double anchorLat = Math.round(cameraLat / 0.08) * 0.08 - 0.032;
        double anchorLng = Math.round(cameraLng / 0.08) * 0.08 + 0.024;
        if (Math.abs(cameraLat - (-6.19)) < 0.06 && Math.abs(cameraLng - 106.83) < 0.06) {
            anchorLat = -6.1785;
            anchorLng = 106.8272;
        }

        // Gentle canal ribbon
        double[] c1 = project(anchorLat + 0.025, anchorLng - 0.030, cameraLat, cameraLng, w, h, scale);
        double[] c2 = project(anchorLat - 0.004, anchorLng - 0.005, cameraLat, cameraLng, w, h, scale);
        double[] c3 = project(anchorLat - 0.030, anchorLng + 0.026, cameraLat, cameraLng, w, h, scale);
        gc.setStroke(Color.web("#D5E3EE"));
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        gc.setLineWidth(Math.max(10.0, 16.0 * zoom));
        gc.strokePolyline(new double[]{c1[0], c2[0], c3[0]}, new double[]{c1[1], c2[1], c3[1]}, 3);

        // Central landmark park
        double[] parkPt = project(anchorLat, anchorLng, cameraLat, cameraLng, w, h, scale);
        double pw = 128.0 * zoom;
        double ph = 92.0 * zoom;
        gc.setFill(Color.web("#D4E6CC"));
        gc.fillRoundRect(parkPt[0] - pw / 2.0, parkPt[1] - ph / 2.0, pw, ph, 24, 24);
        gc.setStroke(Color.web("#B7D0AD"));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(parkPt[0] - pw / 2.0, parkPt[1] - ph / 2.0, pw, ph, 24, 24);

        gc.setFill(Color.web("#00105B"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11.5));
        gc.fillText("🌳 Taman Kota", parkPt[0] - 38, parkPt[1] + 4);
    }

    private void drawWorldAvenues(GraphicsContext gc, double w, double h, double scale) {
        double refLat = userLat;
        double refLng = userLng;
        if (Math.abs(cameraLat - (-6.19)) < 0.06 && Math.abs(cameraLng - 106.83) < 0.06) {
            refLat = -6.1880;
            refLng = 106.8231;
        }

        double[] nsTop = project(refLat + 0.045, refLng, cameraLat, cameraLng, w, h, scale);
        double[] nsBot = project(refLat - 0.045, refLng, cameraLat, cameraLng, w, h, scale);

        double[] ewLeft = project(refLat - 0.004, refLng - 0.055, cameraLat, cameraLng, w, h, scale);
        double[] ewRight = project(refLat + 0.004, refLng + 0.055, cameraLat, cameraLng, w, h, scale);

        double[] diag1 = project(refLat + 0.032, refLng + 0.015, cameraLat, cameraLng, w, h, scale);
        double[] diag2 = project(refLat - 0.032, refLng + 0.012, cameraLat, cameraLng, w, h, scale);

        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(Math.max(10.0, 15.0 * zoom));
        gc.strokeLine(nsTop[0], nsTop[1], nsBot[0], nsBot[1]);
        gc.strokeLine(ewLeft[0], ewLeft[1], ewRight[0], ewRight[1]);

        gc.setLineWidth(Math.max(7.0, 10.5 * zoom));
        gc.strokeLine(diag1[0], diag1[1], diag2[0], diag2[1]);

        // Cute dashed avenue centerlines
        gc.setStroke(Color.rgb(96, 97, 182, 0.22));
        gc.setLineWidth(1.5);
        gc.setLineDashes(6.0, 6.0);
        gc.strokeLine(nsTop[0], nsTop[1], nsBot[0], nsBot[1]);
        gc.strokeLine(ewLeft[0], ewLeft[1], ewRight[0], ewRight[1]);
        gc.setLineDashes(null);

        String mainAvenue = cityName.contains("Bandung") ? "Jl. Asia Afrika"
                : (cityName.contains("Surabaya") ? "Jl. Tunjungan"
                : (cityName.contains("Selatan") ? "Jl. Jend. Sudirman" : "Jl. M.H. Thamrin"));
        String crossAvenue = cityName.contains("Bandung") ? "Jl. Braga"
                : (cityName.contains("Surabaya") ? "Jl. Pemuda"
                : (cityName.contains("Selatan") ? "Jl. Blok M" : "Jl. Kebon Sirih"));

        drawStreetPill(gc, mainAvenue, nsTop[0] + 10, Math.max(36, Math.min(h - 44, h * 0.22)));
        drawStreetPill(gc, crossAvenue, Math.max(44, Math.min(w - 140, w * 0.60)),
                (ewLeft[1] + ewRight[1]) / 2.0 - 12);
    }

    private void drawStreetPill(GraphicsContext gc, String label, double x, double y) {
        double width = computeTextWidth(label, 11.0, true) + 16.0;
        gc.setFill(Color.rgb(255, 255, 255, 0.90));
        gc.fillRoundRect(x, y - 13, width, 20, 10, 10);
        gc.setStroke(Color.rgb(0, 16, 91, 0.14));
        gc.setLineWidth(1.0);
        gc.strokeRoundRect(x, y - 13, width, 20, 10, 10);
        gc.setFill(Color.web("#00105B"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11.0));
        gc.fillText(label, x + 8, y + 1);
    }

    private void drawWalkingRoute(GraphicsContext gc, double w, double h, double scale) {
        if (routeCoords.size() < 2) {
            return;
        }
        gc.setStroke(Color.rgb(96, 97, 182, 0.25));
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineWidth(10.0);
        for (int i = 0; i < routeCoords.size() - 1; i++) {
            double[] p1 = project(routeCoords.get(i)[0], routeCoords.get(i)[1], cameraLat, cameraLng, w, h, scale);
            double[] p2 = project(routeCoords.get(i + 1)[0], routeCoords.get(i + 1)[1], cameraLat, cameraLng, w, h, scale);
            gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);
        }

        gc.setStroke(Color.web("#6061B6"));
        gc.setLineWidth(4.5);
        gc.setLineDashes(10.0, 7.0);
        gc.setLineDashOffset(-pulsePhase * 34.0);
        for (int i = 0; i < routeCoords.size() - 1; i++) {
            double[] p1 = project(routeCoords.get(i)[0], routeCoords.get(i)[1], cameraLat, cameraLng, w, h, scale);
            double[] p2 = project(routeCoords.get(i + 1)[0], routeCoords.get(i + 1)[1], cameraLat, cameraLng, w, h, scale);
            gc.strokeLine(p1[0], p1[1], p2[0], p2[1]);
        }
        gc.setLineDashes(null);
        gc.setLineDashOffset(0.0);
    }

    private void drawFacilityPins(GraphicsContext gc, double w, double h, double scale) {
        screenFacilityCoords.clear();
        if (!showFacilities) {
            return;
        }
        // Draw partial-data pins first, then verified/selected pins on top for clear visual hierarchy
        List<Facility> ordered = new ArrayList<>(facilities);
        ordered.sort((a, b) -> {
            int pa = (selectedFacilityId != null && selectedFacilityId == a.getFacilityId()) ? 2
                    : (a.resolveDataConfidence() == DataConfidence.VERIFIED ? 1 : 0);
            int pb = (selectedFacilityId != null && selectedFacilityId == b.getFacilityId()) ? 2
                    : (b.resolveDataConfidence() == DataConfidence.VERIFIED ? 1 : 0);
            return Integer.compare(pa, pb);
        });

        List<double[]> placedLabels = new ArrayList<>();
        for (Facility f : ordered) {
            double[] pt = project(f.getLatitude(), f.getLongitude(), cameraLat, cameraLng, w, h, scale);
            if (pt[0] < -40 || pt[0] > w + 40 || pt[1] < -40 || pt[1] > h + 40) {
                continue;
            }
            screenFacilityCoords.put(f.getFacilityId(), pt);

            boolean verified = f.resolveDataConfidence() == DataConfidence.VERIFIED;
            boolean hovered = hoveredFacilityId != null && hoveredFacilityId == f.getFacilityId();
            boolean selected = selectedFacilityId != null && selectedFacilityId == f.getFacilityId();
            double baseScale = verified ? 1.0 : 0.84;
            double s = (hovered || selected) ? Math.max(1.16, baseScale * 1.24) : baseScale;
            double r = 15.5 * s;
            double cx = pt[0];
            double cy = pt[1] - 14.0 * s;

            // Ground shadow
            gc.setFill(Color.rgb(0, 16, 91, 0.20));
            gc.fillOval(pt[0] - 8 * s, pt[1] - 3, 16 * s, 6);

            if (selected) {
                gc.setFill(Color.rgb(96, 97, 182, 0.26));
                gc.fillOval(cx - r - 6, cy - r - 6, (r + 6) * 2, (r + 6) * 2);
            }

            // Teardrop pointer & head
            Color pinFill = (hovered || selected) ? Color.web("#00105B")
                    : (verified ? Color.web("#00105B") : Color.web("#6061B6"));
            gc.setFill(pinFill);
            gc.fillPolygon(
                    new double[]{cx - 8 * s, cx + 8 * s, pt[0]},
                    new double[]{cy + 8 * s, cy + 8 * s, pt[1] + 1},
                    3
            );
            gc.fillOval(cx - r, cy - r, r * 2, r * 2);
            gc.setStroke(selected ? Color.web("#C9B5E0") : (verified ? Color.WHITE : Color.web("#FCF9EC")));
            gc.setLineWidth(selected ? 3.0 : 2.2);
            gc.strokeOval(cx - r, cy - r, r * 2, r * 2);

            if (verified) {
                gc.setFill(Color.web("#1B7F46"));
                gc.fillOval(cx + r - 9, cy - r - 2, 11, 11);
                gc.setStroke(Color.WHITE);
                gc.setLineWidth(1.5);
                gc.strokeOval(cx + r - 9, cy - r - 2, 11, 11);
            }

            gc.setFill(Color.WHITE);
            double symFont = (hovered || selected) ? 14.0 : (verified ? 12.5 : 11.0);
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, symFont));
            String sym = symbolForCategory(f.getCategoryName());
            double sw = computeTextWidth(sym, symFont, true);
            gc.fillText(sym, cx - sw / 2.0, cy + 4.5);

            // Show non-overlapping name captions when zoomed in, verified, or selected
            boolean shouldTryLabel = !hovered && f.getFacilityName() != null
                    && (selected || (verified && zoom >= 0.45) || zoom >= 0.85);
            if (shouldTryLabel) {
                String label = f.getFacilityName().length() > 24
                        ? f.getFacilityName().substring(0, 23) + "…"
                        : f.getFacilityName();
                double tw = computeTextWidth(label, 11.0, true) + 14.0;
                double lx = pt[0] - tw / 2.0;
                double ly = pt[1] + 2.0;
                double lh = 19.0;
                boolean overlaps = false;
                if (!selected) {
                    for (double[] box : placedLabels) {
                        if (lx < box[0] + box[2] + 4 && lx + tw + 4 > box[0]
                                && ly < box[1] + box[3] + 3 && ly + lh + 3 > box[1]) {
                            overlaps = true;
                            break;
                        }
                    }
                }
                if (!overlaps) {
                    placedLabels.add(new double[]{lx, ly, tw, lh});
                    drawMiniPinCaption(gc, label, pt[0], pt[1] + 15.0, selected);
                }
            }
        }
    }

    private void drawPresencePins(GraphicsContext gc, double w, double h, double scale) {
        screenPresenceCoords.clear();
        if (!showPresence) {
            return;
        }
        for (PresencePoint p : presencePoints) {
            double[] pt = project(p.getLatitude(), p.getLongitude(), cameraLat, cameraLng, w, h, scale);
            screenPresenceCoords.put(p.getPresenceIdHash(), pt);

            boolean hovered = hoveredPresenceId != null && hoveredPresenceId.equals(p.getPresenceIdHash());
            boolean needsHelp = p.getAssistanceStatus() == AssistanceStatus.NEEDS_ASSISTANCE;

            double waveRadius = 17.0 + pulsePhase * (needsHelp ? 18.0 : 11.0);
            double waveAlpha = (1.0 - pulsePhase) * (needsHelp ? 0.65 : 0.40);
            gc.setFill(Color.rgb(201, 181, 224, waveAlpha));
            gc.fillOval(pt[0] - waveRadius, pt[1] - waveRadius, waveRadius * 2, waveRadius * 2);

            double coreR = hovered ? 17.5 : 15.0;
            gc.setFill(Color.web("#6061B6"));
            gc.fillOval(pt[0] - coreR, pt[1] - coreR, coreR * 2, coreR * 2);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2.4);
            gc.strokeOval(pt[0] - coreR, pt[1] - coreR, coreR * 2, coreR * 2);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13.5));
            gc.fillText("♿", pt[0] - 6.5, pt[1] + 5.0);
        }
    }

    private void drawUserPinAndMovePreview(GraphicsContext gc, double w, double h, double scale) {
        double[] currentPt = project(userLat, userLng, cameraLat, cameraLng, w, h, scale);

        boolean previewActive = (moveLocationMode && pointerX >= 0 && pointerY >= 0) || draggingUserPin;
        if (previewActive) {
            double targetX = pointerX;
            double targetY = pointerY;
            double[] targetWorld = unproject(targetX, targetY, cameraLat, cameraLng, w, h, scale);
            double distMeters = DistanceCalculator.distanceMeters(userLat, userLng, targetWorld[0], targetWorld[1]);

            // Dashed tether from old location to new cursor location
            gc.setStroke(Color.web("#00105B"));
            gc.setLineWidth(2.2);
            gc.setLineDashes(6.0, 5.0);
            gc.strokeLine(currentPt[0], currentPt[1], targetX, targetY);
            gc.setLineDashes(null);

            double bounce = Math.sin(pulsePhase * Math.PI * 2.0) * 3.5;
            gc.setFill(Color.rgb(96, 97, 182, 0.25));
            gc.fillOval(targetX - 20, targetY - 20, 40, 40);
            gc.setFill(Color.web("#6061B6"));
            gc.fillOval(targetX - 14, targetY - 14 + bounce, 28, 28);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2.5);
            gc.strokeOval(targetX - 14, targetY - 14 + bounce, 28, 28);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            gc.fillText("◎", targetX - 6, targetY + 5 + bounce);

            String hint = (draggingUserPin ? "Lepas di sini · " : "Klik untuk pindah · ")
                    + DistanceCalculator.formatDistance(distMeters);
            drawFloatingBubble(gc, hint, String.format(Locale.US, "%.4f, %.4f", targetWorld[0], targetWorld[1]),
                    targetX, targetY - 24, w);
        }

        // User pin outer pulse beacon
        double beaconR = 16.0 + Math.sin(pulsePhase * Math.PI * 2.0) * 3.0;
        gc.setFill(Color.rgb(0, 16, 91, 0.16));
        gc.fillOval(currentPt[0] - beaconR - 5, currentPt[1] - beaconR - 5, (beaconR + 5) * 2, (beaconR + 5) * 2);

        double pinR = hoveringUserPin ? 16.5 : 14.5;
        gc.setFill(Color.web("#00105B"));
        gc.fillOval(currentPt[0] - pinR, currentPt[1] - pinR, pinR * 2, pinR * 2);
        gc.setStroke(Color.web("#FCF9EC"));
        gc.setLineWidth(3.0);
        gc.strokeOval(currentPt[0] - pinR, currentPt[1] - pinR, pinR * 2, pinR * 2);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13.0));
        gc.fillText("◎", currentPt[0] - 6.0, currentPt[1] + 4.5);

        String userBadge = hoveringUserPin ? "Lokasi Anda · Seret untuk geser" : "Lokasi Anda";
        drawMiniPinCaption(gc, userBadge, currentPt[0], currentPt[1] + 24);
    }

    private void drawMiniPinCaption(GraphicsContext gc, String text, double centerX, double baselineY) {
        drawMiniPinCaption(gc, text, centerX, baselineY, false);
    }

    private void drawMiniPinCaption(GraphicsContext gc, String text, double centerX, double baselineY, boolean emphasized) {
        String label = text.length() > 26 ? text.substring(0, 25) + "…" : text;
        double tw = computeTextWidth(label, 11.0, true) + 14.0;
        gc.setFill(emphasized ? Color.web("#00105B") : Color.rgb(255, 255, 255, 0.93));
        gc.fillRoundRect(centerX - tw / 2.0, baselineY - 13, tw, 19, 10, 10);
        gc.setStroke(emphasized ? Color.web("#C9B5E0") : Color.rgb(0, 16, 91, 0.18));
        gc.setLineWidth(1.0);
        gc.strokeRoundRect(centerX - tw / 2.0, baselineY - 13, tw, 19, 10, 10);

        gc.setFill(emphasized ? Color.WHITE : Color.web("#00105B"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11.0));
        gc.fillText(label, centerX - tw / 2.0 + 7.0, baselineY + 1);
    }

    private void drawHoverTooltip(GraphicsContext gc, double w, double h) {
        if (moveLocationMode || draggingUserPin) {
            return;
        }
        if (hoveredFacilityId != null) {
            double[] pt = screenFacilityCoords.get(hoveredFacilityId);
            Facility fac = facilities.stream()
                    .filter(f -> f.getFacilityId() == hoveredFacilityId)
                    .findFirst()
                    .orElse(null);
            if (pt != null && fac != null) {
                double dist = DistanceCalculator.distanceMeters(userLat, userLng, fac.getLatitude(), fac.getLongitude());
                String title = fac.getFacilityName() != null ? fac.getFacilityName() : "Fasilitas";
                String statusTag = fac.resolveDataConfidence().getBadgeText();
                String sub = (fac.getCategoryName() != null ? fac.getCategoryName() : "Publik")
                        + " · " + DistanceCalculator.formatDistance(dist) + " · " + statusTag;
                drawFloatingBubble(gc, title, sub, pt[0], pt[1] - 38, w);
            }
        } else if (hoveredPresenceId != null) {
            double[] pt = screenPresenceCoords.get(hoveredPresenceId);
            PresencePoint pres = presencePoints.stream()
                    .filter(p -> hoveredPresenceId.equals(p.getPresenceIdHash()))
                    .findFirst()
                    .orElse(null);
            if (pt != null && pres != null) {
                double dist = DistanceCalculator.distanceMeters(userLat, userLng, pres.getLatitude(), pres.getLongitude());
                String title = pres.getAccessibilityPreference() != null
                        ? pres.getAccessibilityPreference().getLabel() : "Pengguna disabilitas";
                String sub = (pres.getAssistanceStatus() != null ? pres.getAssistanceStatus().getLabel() : "")
                        + " · " + DistanceCalculator.formatDistance(dist);
                drawFloatingBubble(gc, title, sub, pt[0], pt[1] - 24, w);
            }
        }
    }

    private void drawFloatingBubble(GraphicsContext gc, String title, String subtitle,
                                    double anchorX, double anchorY, double canvasWidth) {
        double w1 = computeTextWidth(title, 12.5, true);
        double w2 = computeTextWidth(subtitle, 11.0, false);
        double boxW = Math.max(w1, w2) + 24.0;
        double boxH = 44.0;

        double bx = Math.max(10.0, Math.min(canvasWidth - boxW - 10.0, anchorX - boxW / 2.0));
        double by = Math.max(10.0, anchorY - boxH - 6.0);

        gc.setFill(Color.rgb(0, 16, 91, 0.96));
        gc.fillRoundRect(bx, by, boxW, boxH, 12, 12);
        gc.setStroke(Color.web("#C9B5E0"));
        gc.setLineWidth(1.2);
        gc.strokeRoundRect(bx, by, boxW, boxH, 12, 12);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12.5));
        gc.fillText(title, bx + 12, by + 18);

        gc.setFill(Color.web("#FCF9EC"));
        gc.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 11.0));
        gc.fillText(subtitle, bx + 12, by + 35);
    }

    private void drawScaleBar(GraphicsContext gc, double h, double scale) {
        double metersPerPixel = 111_320.0 / scale;
        double targetMeters = metersPerPixel * 80.0;
        int roundedMeters = targetMeters > 15000 ? 20000
                : (targetMeters > 7500 ? 10000
                : (targetMeters > 3500 ? 5000
                : (targetMeters > 1500 ? 2000
                : (targetMeters > 600 ? 1000
                : (targetMeters > 350 ? 500
                : (targetMeters > 180 ? 250 : 100))))));
        double barPx = Math.max(44.0, Math.min(130.0, roundedMeters / metersPerPixel));

        double x = 16.0;
        double y = h - 48.0;
        gc.setFill(Color.rgb(255, 255, 255, 0.90));
        gc.fillRoundRect(x, y - 16, barPx + 22, 24, 10, 10);
        gc.setStroke(Color.web("#00105B"));
        gc.setLineWidth(2.0);
        gc.strokeLine(x + 10, y - 2, x + 10 + barPx, y - 2);
        gc.strokeLine(x + 10, y - 7, x + 10, y + 1);
        gc.strokeLine(x + 10 + barPx, y - 7, x + 10 + barPx, y + 1);

        gc.setFill(Color.web("#00105B"));
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10.5));
        String label = roundedMeters >= 1000 ? (roundedMeters / 1000.0) + " km" : roundedMeters + " m";
        gc.fillText(label, x + 14, y - 5);
    }

    public static String symbolForCategory(String category) {
        if (category == null) {
            return "▣";
        }
        String lower = category.toLowerCase(Locale.ROOT);
        if (lower.contains("rumah sakit")) {
            return "+";
        }
        if (lower.contains("pendidikan")) {
            return "▤";
        }
        if (lower.contains("publik")) {
            return "🌳";
        }
        return "▣";
    }

    private double computeTextWidth(String text, double fontSize, boolean bold) {
        if (text == null || text.isEmpty()) {
            return 0.0;
        }
        textMeasurer.setText(text);
        textMeasurer.setFont(Font.font("Segoe UI", bold ? FontWeight.BOLD : FontWeight.NORMAL, fontSize));
        return textMeasurer.getLayoutBounds().getWidth();
    }
}
