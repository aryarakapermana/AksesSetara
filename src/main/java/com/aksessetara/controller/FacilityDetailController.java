package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.service.MapService;
import com.aksessetara.util.DistanceCalculator;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.Locale;

/**
 * Controller for 05-Facility-Detail: displays full accessibility checklist, mini-map preview, and navigation action.
 */
public class FacilityDetailController {

    @FXML
    private Label facilityTitleLabel;

    @FXML
    private Label breadcrumbLabel;

    @FXML
    private Label addressLabel;

    @FXML
    private Label phoneLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private VBox checklistContainer;

    @FXML
    private Canvas miniMapCanvas;

    @FXML
    private Label coordinatesLabel;

    private MainShellController mainShellController;
    private Facility facility;

    public void setMainShellController(MainShellController mainShellController) {
        this.mainShellController = mainShellController;
    }

    public void setFacility(Facility facility) {
        this.facility = facility;
        if (facility == null) {
            return;
        }

        MapService mapService = AppContext.getInstance().getMapService();
        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                facility.getLatitude(), facility.getLongitude());

        facilityTitleLabel.setText(facility.getFacilityName());
        breadcrumbLabel.setText(facility.getCategoryName() + "  /  " + facility.getCity()
                + "  /  " + DistanceCalculator.formatDistance(dist) + " dari lokasi Anda");
        addressLabel.setText(facility.getAddress());
        phoneLabel.setText("☎  " + (facility.getPhone() != null && !facility.getPhone().isBlank()
                ? facility.getPhone() : "Nomor telepon belum tersedia"));
        descriptionLabel.setText(facility.getDescription() != null ? facility.getDescription() : "");
        coordinatesLabel.setText(String.format(Locale.US, "⌖  %.4f, %.4f",
                facility.getLatitude(), facility.getLongitude()));

        renderChecklist(facility);
        drawMiniMap();
    }

    private void renderChecklist(Facility facility) {
        checklistContainer.getChildren().clear();
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            HBox row = new HBox(12.0);
            row.setStyle("-fx-padding: 6 0; -fx-border-color: transparent transparent rgba(0,16,91,0.08) transparent;");

            Label featureName = new Label(item.getFeatureName());
            featureName.getStyleClass().add("body-text");
            featureName.setPrefWidth(170.0);

            Label badge = new Label(item.getAvailability().getBadgeText());
            if (item.getAvailability() == AvailabilityStatus.AVAILABLE) {
                badge.getStyleClass().add("badge-available");
            } else if (item.getAvailability() == AvailabilityStatus.UNAVAILABLE) {
                badge.getStyleClass().add("badge-unavailable");
            } else {
                badge.getStyleClass().add("badge-unknown");
            }

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label notes = new Label(item.getNotes());
            notes.getStyleClass().add("caption-text");
            notes.setWrapText(true);

            row.getChildren().addAll(featureName, badge, spacer, notes);
            checklistContainer.getChildren().add(row);
        }
    }

    private void drawMiniMap() {
        GraphicsContext gc = miniMapCanvas.getGraphicsContext2D();
        double w = miniMapCanvas.getWidth();
        double h = miniMapCanvas.getHeight();

        gc.setFill(Color.web("#EFEAD8"));
        gc.fillRect(0, 0, w, h);
        gc.setFill(Color.web("#E3DEC9"));
        for (double x = 16; x < w - 20; x += 56) {
            for (double y = 14; y < h - 20; y += 48) {
                gc.fillRoundRect(x, y, 40, 34, 6, 6);
            }
        }
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(8);
        gc.strokeLine(0, h * 0.65, w, h * 0.55);
        gc.strokeLine(w * 0.45, 0, w * 0.52, h);

        gc.setFill(Color.web("#00105B"));
        gc.fillOval(w / 2.0 - 18, h / 2.0 - 18, 36, 36);
        gc.setFill(Color.WHITE);
        gc.fillText("▣", w / 2.0 - 5, h / 2.0 + 5);
    }

    @FXML
    private void handleBackToCatalog() {
        if (mainShellController != null) {
            mainShellController.handleOpenCatalog();
        }
    }

    @FXML
    private void handleOpenInMap() {
        if (mainShellController != null && facility != null) {
            mainShellController.openMapsWithRouteTo(facility);
        }
    }
}
