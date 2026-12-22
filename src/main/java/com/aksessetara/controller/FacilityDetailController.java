package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.CoordinateAccuracy;
import com.aksessetara.enums.DataConfidence;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityBookmark;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.service.BookmarkService;
import com.aksessetara.service.MapService;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;
import com.aksessetara.util.FeatureIconFactory;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.Locale;

/**
 * Controller for 05-Facility-Detail: displays full accessibility checklist, data freshness,
 * coordinate accuracy, mini-map preview, and safe routing disclaimer.
 */
public class FacilityDetailController {

    @FXML private Label facilityTitleLabel;
    @FXML private Label confidenceBadgeLabel;
    @FXML private Label lastVerifiedLabel;
    @FXML private Label breadcrumbLabel;
    @FXML private Label addressLabel;
    @FXML private Label phoneLabel;
    @FXML private Label descriptionLabel;
    @FXML private VBox checklistContainer;
    @FXML private Canvas miniMapCanvas;
    @FXML private Label coordinatesLabel;
    @FXML private Label coordinateAccuracyLabel;
    @FXML private Button openInMapButton;
    @FXML private VBox bookmarkCard;
    @FXML private Label bookmarkTitleLabel;
    @FXML private TextField bookmarkNoteField;
    @FXML private Button saveBookmarkButton;
    @FXML private Button removeBookmarkButton;
    @FXML private Label bookmarkStatusLabel;

    private MainShellController mainShellController;
    private Facility facility;
    private boolean isAdmin;
    private boolean bookmarked;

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

        facilityTitleLabel.setText(facility.getFacilityName() != null ? facility.getFacilityName() : "Tanpa nama");

        DataConfidence confidence = facility.resolveDataConfidence();
        int totalItems = Math.max(1, facility.getAccessibilityItems().size());
        int confirmed = facility.getConfirmedFeatureCount();
        if (confidenceBadgeLabel != null) {
            confidenceBadgeLabel.setText(confidence.getBadgeText() + " (" + confirmed + "/" + totalItems + " fitur)");
            confidenceBadgeLabel.getStyleClass().removeAll("badge-available", "badge-partial", "badge-unknown");
            confidenceBadgeLabel.getStyleClass().add(confidence == DataConfidence.VERIFIED ? "badge-available"
                    : (confidence == DataConfidence.PARTIAL ? "badge-partial" : "badge-unknown"));
        }
        if (lastVerifiedLabel != null) {
            lastVerifiedLabel.setText(facility.getFormattedLastVerified());
        }

        String categoryText = facility.getCategoryName() != null && !facility.getCategoryName().isBlank()
                ? facility.getCategoryName() : "Fasilitas";
        String cityText = facility.getCity() != null && !facility.getCity().isBlank()
                ? facility.getCity() : "-";
        breadcrumbLabel.setText(categoryText + "  /  " + cityText
                + "  /  " + DistanceCalculator.formatDistance(dist) + " dari lokasi Anda");
        addressLabel.setText(facility.getAddress() != null && !facility.getAddress().isBlank()
                ? facility.getAddress() : "Alamat belum tersedia");
        phoneLabel.setText("☎  " + (facility.getPhone() != null && !facility.getPhone().isBlank()
                ? facility.getPhone() : "Nomor telepon belum tersedia"));
        descriptionLabel.setText(facility.getDescription() != null ? facility.getDescription() : "");
        coordinatesLabel.setText(String.format(Locale.US, "⌖  %.4f, %.4f",
                facility.getLatitude(), facility.getLongitude()));

        CoordinateAccuracy accuracy = facility.getCoordinateAccuracy();
        if (coordinateAccuracyLabel != null) {
            coordinateAccuracyLabel.setText(accuracy.getBadgeText());
        }
        if (openInMapButton != null) {
            boolean approx = accuracy == CoordinateAccuracy.APPROX_CITY;
            openInMapButton.setDisable(approx);
            openInMapButton.setText(approx
                    ? "Rute dinonaktifkan (koordinat perkiraan)"
                    : "Buka di Peta & Navigasi");
        }

        renderChecklist(facility);
        drawMiniMap();
        initBookmarkSection(facility);
    }

    private void initBookmarkSection(Facility target) {
        AppContext context = AppContext.getInstance();
        this.isAdmin = context.getAuthService().getCurrentSession()
                .map(UserSession::getUser)
                .map(User::isAdmin)
                .orElse(false);

        if (bookmarkCard == null) {
            return;
        }
        bookmarkCard.setVisible(!isAdmin);
        bookmarkCard.setManaged(!isAdmin);
        if (isAdmin) {
            return;
        }

        setBookmarkStatus(null, false);
        updateBookmarkUiState(false, "");
        BookmarkService bookmarkService = context.getBookmarkService();
        bookmarkService.findMyBookmarkForFacilityAsync(target.getFacilityId())
                .whenComplete((bmOpt, err) -> AsyncUiRunner.runOnUi(() -> {
                    if (err == null && bmOpt != null && bmOpt.isPresent()) {
                        FacilityBookmark bm = bmOpt.get();
                        updateBookmarkUiState(true, bm.getPersonalNote());
                    }
                }));
    }

    private void updateBookmarkUiState(boolean saved, String note) {
        this.bookmarked = saved;
        if (bookmarkTitleLabel != null) {
            bookmarkTitleLabel.setText(saved ? "★  Tersimpan di Favorit" : "☆  Simpan ke Favorit");
        }
        if (bookmarkNoteField != null && note != null) {
            bookmarkNoteField.setText(note);
        }
        if (saveBookmarkButton != null) {
            saveBookmarkButton.setText(saved ? "✓  Perbarui Catatan" : "★  Simpan ke Favorit");
        }
        if (removeBookmarkButton != null) {
            removeBookmarkButton.setVisible(saved);
            removeBookmarkButton.setManaged(saved);
        }
    }

    @FXML
    private void handleSaveBookmark() {
        if (isAdmin || facility == null) {
            return;
        }
        saveBookmarkButton.setDisable(true);
        setBookmarkStatus("Menyimpan ke favorit…", false);
        String note = bookmarkNoteField != null ? bookmarkNoteField.getText() : "";
        AppContext.getInstance().getBookmarkService()
                .saveOrUpdateBookmarkAsync(facility.getFacilityId(), note)
                .whenComplete((saved, error) -> AsyncUiRunner.runOnUi(() -> {
                    saveBookmarkButton.setDisable(false);
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        setBookmarkStatus("×  " + (cause.getMessage() != null ? cause.getMessage() : "Gagal menyimpan favorit."), true);
                        return;
                    }
                    String savedNote = saved != null ? saved.getPersonalNote() : note;
                    updateBookmarkUiState(true, savedNote);
                    setBookmarkStatus("✓  Fasilitas tersimpan di menu Fasilitas Favorit.", false);
                }));
    }

    @FXML
    private void handleRemoveBookmark() {
        if (isAdmin || facility == null || !bookmarked) {
            return;
        }
        removeBookmarkButton.setDisable(true);
        AppContext.getInstance().getBookmarkService()
                .removeBookmarkAsync(facility.getFacilityId())
                .whenComplete((v, error) -> AsyncUiRunner.runOnUi(() -> {
                    removeBookmarkButton.setDisable(false);
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        setBookmarkStatus("×  " + (cause.getMessage() != null ? cause.getMessage() : "Gagal menghapus favorit."), true);
                        return;
                    }
                    updateBookmarkUiState(false, "");
                    setBookmarkStatus("✓  Fasilitas dihapus dari daftar favorit.", false);
                }));
    }

    private void setBookmarkStatus(String message, boolean isError) {
        if (bookmarkStatusLabel == null) {
            return;
        }
        boolean visible = message != null && !message.isBlank();
        bookmarkStatusLabel.setVisible(visible);
        bookmarkStatusLabel.setManaged(visible);
        bookmarkStatusLabel.setText(visible ? message : "");
        bookmarkStatusLabel.getStyleClass().removeAll("caption-text", "error-banner-text");
        bookmarkStatusLabel.getStyleClass().add(isError ? "error-banner-text" : "caption-text");
    }

    private void renderChecklist(Facility facility) {
        checklistContainer.getChildren().clear();
        if (facility.getAccessibilityItems() == null || facility.getAccessibilityItems().isEmpty()) {
            Label empty = new Label("Belum ada data fitur aksesibilitas untuk fasilitas ini.");
            empty.getStyleClass().add("caption-text");
            empty.setWrapText(true);
            checklistContainer.getChildren().add(empty);
            return;
        }
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            HBox row = new HBox(10.0);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-padding: 6 0; -fx-border-color: transparent transparent rgba(0,16,91,0.08) transparent;");

            StackPane iconBadge = FeatureIconFactory.createBadgeIcon(item.getFeatureCode(), item.getFeatureName());

            String featName = item.getFeatureName() != null ? item.getFeatureName() : "-";
            Label featureName = new Label(featName);
            featureName.getStyleClass().add("body-text");
            featureName.setPrefWidth(165.0);

            AvailabilityStatus status = item.getAvailability() != null
                    ? item.getAvailability() : AvailabilityStatus.UNKNOWN;
            Label badge = new Label(status.getBadgeText());
            badge.setAccessibleText(featName + ": " + status.getDisplayLabel());
            if (status == AvailabilityStatus.AVAILABLE) {
                badge.getStyleClass().add("badge-available");
            } else if (status == AvailabilityStatus.UNAVAILABLE) {
                badge.getStyleClass().add("badge-unavailable");
            } else {
                badge.getStyleClass().add("badge-unknown");
            }

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            String rawNotes = item.getNotes() != null ? item.getNotes().trim() : "";
            String displayNotes = (status == AvailabilityStatus.UNKNOWN
                    && ("none".equalsIgnoreCase(rawNotes) || rawNotes.toLowerCase(Locale.ROOT).startsWith("belum")))
                    ? "" : rawNotes;
            Label notes = new Label(displayNotes);
            notes.getStyleClass().add("caption-text");
            notes.setWrapText(true);

            row.getChildren().addAll(iconBadge, featureName, badge, spacer, notes);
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
