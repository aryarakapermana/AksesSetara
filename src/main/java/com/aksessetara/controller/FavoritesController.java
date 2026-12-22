package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.DataConfidence;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityBookmark;
import com.aksessetara.service.BookmarkService;
import com.aksessetara.service.MapService;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;
import com.aksessetara.util.FeatureIconFactory;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Controller for Member-only Favorite Facilities page: supports search, inline personal note updates,
 * direct route navigation, and bookmark removal with Loading/Empty/Error/Success states.
 */
public class FavoritesController {

    @FXML private Label countLabel;
    @FXML private TextField searchField;
    @FXML private Label actionStatusLabel;
    @FXML private ScrollPane listScroll;
    @FXML private VBox favoritesContainer;
    @FXML private VBox emptyStateBox;
    @FXML private Label emptyTitleLabel;
    @FXML private Label emptySubtitleLabel;
    @FXML private VBox loadingBox;
    @FXML private VBox errorStateBox;
    @FXML private Label errorMessageLabel;

    private BookmarkService bookmarkService;
    private MapService mapService;
    private MainShellController mainShellController;
    private List<FacilityBookmark> allBookmarks = List.of();

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.bookmarkService = context.getBookmarkService();
        this.mapService = context.getMapService();
        loadBookmarks();
    }

    public void setMainShellController(MainShellController mainShellController) {
        this.mainShellController = mainShellController;
    }

    @FXML
    private void handleRefresh() {
        setActionStatus(null, false);
        loadBookmarks();
    }

    @FXML
    private void handleOpenCatalog() {
        if (mainShellController != null) {
            mainShellController.handleOpenCatalog();
        }
    }

    private void loadBookmarks() {
        showError(false, null);
        showEmpty(false, false);
        setLoading(true);

        bookmarkService.getMyBookmarksAsync()
                .whenComplete((bookmarks, error) -> AsyncUiRunner.runOnUi(() -> {
                    setLoading(false);
                    if (error != null || bookmarks == null) {
                        Throwable cause = error != null && error.getCause() != null ? error.getCause() : error;
                        String msg = cause != null && cause.getMessage() != null
                                ? cause.getMessage()
                                : "Periksa koneksi Anda lalu coba muat ulang.";
                        showError(true, msg);
                        return;
                    }
                    this.allBookmarks = bookmarks;
                    handleFilterChanged();
                }));
    }

    @FXML
    private void handleFilterChanged() {
        String query = searchField != null && searchField.getText() != null
                ? searchField.getText().trim().toLowerCase(Locale.ROOT)
                : "";

        double uLat = mapService.getUserLatitude();
        double uLng = mapService.getUserLongitude();

        List<FacilityBookmark> filtered = allBookmarks.stream()
                .filter(bm -> {
                    Facility f = bm.getFacility();
                    if (f == null) return false;
                    if (query.isEmpty()) return true;
                    return containsIgnoreCase(f.getFacilityName(), query)
                            || containsIgnoreCase(f.getCity(), query)
                            || containsIgnoreCase(f.getCategoryName(), query)
                            || containsIgnoreCase(bm.getPersonalNote(), query);
                })
                .sorted(Comparator.comparingDouble(bm -> DistanceCalculator.distanceMeters(
                        uLat, uLng, bm.getFacility().getLatitude(), bm.getFacility().getLongitude())))
                .toList();

        countLabel.setText(allBookmarks.size() + " tersimpan");
        renderBookmarks(filtered, !query.isEmpty() && !allBookmarks.isEmpty());
    }

    private void renderBookmarks(List<FacilityBookmark> items, boolean filteredOut) {
        favoritesContainer.getChildren().clear();
        if (items.isEmpty()) {
            showEmpty(true, filteredOut);
            return;
        }
        showEmpty(false, false);

        for (FacilityBookmark bm : items) {
            favoritesContainer.getChildren().add(buildBookmarkCard(bm));
        }
    }

    private VBox buildBookmarkCard(FacilityBookmark bookmark) {
        Facility facility = bookmark.getFacility();
        VBox card = new VBox(10.0);
        card.getStyleClass().add("card-surface");
        card.setPadding(new Insets(16.0, 18.0, 16.0, 18.0));
        card.setMinHeight(Region.USE_PREF_SIZE);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        double dist = DistanceCalculator.distanceMeters(
                mapService.getUserLatitude(), mapService.getUserLongitude(),
                facility.getLatitude(), facility.getLongitude());

        // Top row: category badge + confidence badge + distance
        HBox topRow = new HBox(8.0);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label catBadge = new Label(facility.getCategoryName() != null ? facility.getCategoryName() : "Fasilitas");
        catBadge.getStyleClass().add("badge-session");

        DataConfidence confidence = facility.resolveDataConfidence();
        Label confBadge = new Label(confidence.getBadgeText());
        confBadge.getStyleClass().addAll(
                confidence == DataConfidence.VERIFIED ? "badge-available"
                        : (confidence == DataConfidence.PARTIAL ? "badge-partial" : "badge-unknown"),
                "nearby-badge-mini"
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label distLabel = new Label((facility.getCity() != null ? facility.getCity() + " · " : "")
                + DistanceCalculator.formatDistance(dist));
        distLabel.getStyleClass().add("caption-text");
        topRow.getChildren().addAll(catBadge, confBadge, spacer, distLabel);

        Label titleLabel = new Label("★  " + (facility.getFacilityName() != null ? facility.getFacilityName() : "Tanpa nama"));
        titleLabel.getStyleClass().add("heading-md");
        titleLabel.setWrapText(true);

        // Available feature highlights (max 4)
        FlowPane featureChips = new FlowPane(6.0, 6.0);
        List<FacilityAccessibility> available = new ArrayList<>();
        for (FacilityAccessibility item : facility.getAccessibilityItems()) {
            if (item.getAvailability() == AvailabilityStatus.AVAILABLE) {
                available.add(item);
            }
        }
        int shown = 0;
        for (FacilityAccessibility item : available) {
            if (shown >= 4) break;
            String featName = item.getFeatureName() != null ? item.getFeatureName() : "";
            Label chip = new Label("✓ " + featName);
            chip.setGraphic(FeatureIconFactory.createInlineIcon(item.getFeatureCode(), featName, 11.5));
            chip.setGraphicTextGap(5.0);
            chip.getStyleClass().add("badge-available");
            featureChips.getChildren().add(chip);
            shown++;
        }

        // Inline personal note editor (Update CRUD)
        HBox noteRow = new HBox(8.0);
        noteRow.setAlignment(Pos.CENTER_LEFT);
        TextField noteField = new TextField(bookmark.getPersonalNote());
        noteField.setPromptText("Tambahkan catatan pribadi (mis. pintu masuk paling landai)…");
        noteField.setAccessibleText("Catatan pribadi untuk " + facility.getFacilityName());
        noteField.getStyleClass().add("input-field");
        HBox.setHgrow(noteField, Priority.ALWAYS);

        Button saveNoteBtn = new Button("Simpan Catatan");
        saveNoteBtn.getStyleClass().add("btn-secondary");
        saveNoteBtn.setAccessibleText("Simpan catatan pribadi untuk " + facility.getFacilityName());
        saveNoteBtn.setOnAction(e -> handleSaveNote(bookmark, noteField, saveNoteBtn));
        noteRow.getChildren().addAll(noteField, saveNoteBtn);

        // Quick action row
        HBox actionsRow = new HBox(10.0);
        actionsRow.setAlignment(Pos.CENTER_LEFT);

        Button detailBtn = new Button("Lihat Detail");
        detailBtn.getStyleClass().add("btn-secondary");
        detailBtn.setAccessibleText("Buka detail fasilitas " + facility.getFacilityName());
        detailBtn.setOnAction(e -> {
            if (mainShellController != null) {
                mainShellController.openFacilityDetail(facility);
            }
        });

        Button routeBtn = new Button("⌖  Rute di Peta");
        routeBtn.getStyleClass().add("btn-primary");
        routeBtn.setAccessibleText("Buka rute menuju " + facility.getFacilityName() + " di peta");
        routeBtn.setOnAction(e -> {
            if (mainShellController != null) {
                mainShellController.openMapsWithRouteTo(facility);
            }
        });

        Region actSpacer = new Region();
        HBox.setHgrow(actSpacer, Priority.ALWAYS);

        Button removeBtn = new Button("Hapus Favorit");
        removeBtn.getStyleClass().add("link-action");
        removeBtn.setAccessibleText("Hapus " + facility.getFacilityName() + " dari daftar favorit");
        removeBtn.setOnAction(e -> handleRemoveBookmark(bookmark, removeBtn));

        actionsRow.getChildren().addAll(routeBtn, detailBtn, actSpacer, removeBtn);

        card.getChildren().addAll(topRow, titleLabel);
        if (!featureChips.getChildren().isEmpty()) {
            card.getChildren().add(featureChips);
        }
        card.getChildren().addAll(noteRow, actionsRow);
        return card;
    }

    private void handleSaveNote(FacilityBookmark bookmark, TextField noteField, Button saveBtn) {
        saveBtn.setDisable(true);
        String newNote = noteField.getText();
        bookmarkService.saveOrUpdateBookmarkAsync(bookmark.getFacilityId(), newNote)
                .whenComplete((updated, error) -> AsyncUiRunner.runOnUi(() -> {
                    saveBtn.setDisable(false);
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        setActionStatus("×  " + (cause.getMessage() != null ? cause.getMessage() : "Gagal menyimpan catatan."), true);
                        return;
                    }
                    bookmark.setPersonalNote(updated != null ? updated.getPersonalNote() : newNote);
                    noteField.setText(bookmark.getPersonalNote());
                    setActionStatus("✓  Catatan untuk " + bookmark.getFacility().getFacilityName() + " berhasil diperbarui.", false);
                }));
    }

    private void handleRemoveBookmark(FacilityBookmark bookmark, Button removeBtn) {
        removeBtn.setDisable(true);
        String name = bookmark.getFacility() != null ? bookmark.getFacility().getFacilityName() : "fasilitas";
        bookmarkService.removeBookmarkAsync(bookmark.getFacilityId())
                .whenComplete((v, error) -> AsyncUiRunner.runOnUi(() -> {
                    if (error != null) {
                        removeBtn.setDisable(false);
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        setActionStatus("×  " + (cause.getMessage() != null ? cause.getMessage() : "Gagal menghapus favorit."), true);
                        return;
                    }
                    setActionStatus("✓  " + name + " dihapus dari daftar favorit.", false);
                    loadBookmarks();
                }));
    }

    private void setActionStatus(String message, boolean isError) {
        if (actionStatusLabel == null) return;
        boolean visible = message != null && !message.isBlank();
        actionStatusLabel.setVisible(visible);
        actionStatusLabel.setManaged(visible);
        actionStatusLabel.setText(visible ? message : "");
        actionStatusLabel.getStyleClass().removeAll("caption-text", "error-banner-text");
        actionStatusLabel.getStyleClass().add(isError ? "error-banner-text" : "caption-text");
    }

    private void showEmpty(boolean empty, boolean filteredOut) {
        emptyStateBox.setVisible(empty);
        emptyStateBox.setManaged(empty);
        if (empty) {
            emptyTitleLabel.setText(filteredOut
                    ? "Tidak ada favorit yang cocok"
                    : "Belum ada fasilitas favorit");
            emptySubtitleLabel.setText(filteredOut
                    ? "Coba ubah kata kunci pencarian Anda untuk melihat seluruh fasilitas tersimpan."
                    : "Buka detail fasilitas di Katalog lalu klik Simpan ke Favorit agar lebih cepat diakses saat bepergian.");
        }
        listScroll.setVisible(!empty);
        listScroll.setManaged(!empty);
    }

    private void showError(boolean visible, String message) {
        errorStateBox.setVisible(visible);
        errorStateBox.setManaged(visible);
        if (message != null) {
            errorMessageLabel.setText(message);
        }
        if (visible) {
            listScroll.setVisible(false);
            listScroll.setManaged(false);
        }
    }

    private void setLoading(boolean loading) {
        loadingBox.setVisible(loading);
        loadingBox.setManaged(loading);
    }

    private static boolean containsIgnoreCase(String text, String queryLower) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(queryLower);
    }
}
