package com.aksessetara.controller;

import com.aksessetara.config.AppContext;
import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.model.Report;
import com.aksessetara.model.ReportStatusHistory;
import com.aksessetara.service.AdminReportService;
import com.aksessetara.service.FacilityService;
import com.aksessetara.util.AsyncUiRunner;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for Admin-only field audit & report management (admin-reports.fxml).
 */
public class AdminReportsController {

    @FXML private Label totalReportsLabel;
    @FXML private Label pendingReportsLabel;
    @FXML private Label resolvedReportsLabel;

    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private TableView<Report> reportsTable;
    @FXML private TableColumn<Report, String> colReportFacility;
    @FXML private TableColumn<Report, String> colReportType;
    @FXML private TableColumn<Report, String> colReportStatus;

    @FXML private ComboBox<Facility> newFacilityCombo;
    @FXML private ComboBox<String> newTypeCombo;
    @FXML private TextArea newDescriptionArea;

    @FXML private Label selectedReportHeader;
    @FXML private Label selectedReportDesc;
    @FXML private ComboBox<ReportStatus> newStatusCombo;
    @FXML private TextArea adminNoteArea;
    @FXML private CheckBox publishOnResolveCheck;
    @FXML private Label reportActionStatusLabel;
    @FXML private Button updateStatusBtn;
    @FXML private VBox historyListBox;

    private AdminReportService reportService;
    private FacilityService facilityService;
    private List<Report> allReports = List.of();
    private Report selectedReport;

    @FXML
    private void initialize() {
        AppContext context = AppContext.getInstance();
        this.reportService = context.getAdminReportService();
        this.facilityService = context.getFacilityService();

        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "Semua status", "SUBMITTED", "IN_REVIEW", "RESOLVED", "REJECTED"));
        statusFilterCombo.getSelectionModel().selectFirst();

        newTypeCombo.setItems(FXCollections.observableArrayList(
                "AUDIT_LAPANGAN", "VERIFIKASI_FASILITAS", "PEMANTAUAN_TITIK_AKSES"));
        newTypeCombo.getSelectionModel().selectFirst();

        newStatusCombo.setItems(FXCollections.observableArrayList(
                ReportStatus.IN_REVIEW, ReportStatus.RESOLVED, ReportStatus.REJECTED));
        newStatusCombo.getSelectionModel().selectFirst();

        colReportFacility.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFacilityName()));
        colReportType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReportType()));
        colReportStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().getLabel()));

        reportsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                selectReport(n);
            }
        });

        loadInitialData();
    }

    private void loadInitialData() {
        facilityService.getAllFacilitiesAdminAsync().thenAccept(facs -> AsyncUiRunner.runOnUi(() -> {
            newFacilityCombo.setItems(FXCollections.observableArrayList(facs));
            newFacilityCombo.setConverter(new javafx.util.StringConverter<>() {
                @Override
                public String toString(Facility f) {
                    return f != null ? f.getFacilityName() : "";
                }

                @Override
                public Facility fromString(String s) {
                    return null;
                }
            });
            if (!facs.isEmpty()) {
                newFacilityCombo.getSelectionModel().selectFirst();
            }
        }));

        refreshReports();
    }

    private void refreshReports() {
        reportService.getAllReportsAsync().whenComplete((reports, err) -> AsyncUiRunner.runOnUi(() -> {
            if (err != null || reports == null) {
                reportActionStatusLabel.setText("×  Gagal memuat laporan: " + (err != null ? err.getMessage() : ""));
                return;
            }
            this.allReports = reports;
            totalReportsLabel.setText(String.valueOf(reports.size()));
            pendingReportsLabel.setText(String.valueOf(reports.stream()
                    .filter(r -> r.getStatus() == ReportStatus.SUBMITTED || r.getStatus() == ReportStatus.IN_REVIEW)
                    .count()));
            resolvedReportsLabel.setText(String.valueOf(reports.stream()
                    .filter(r -> r.getStatus() == ReportStatus.RESOLVED)
                    .count()));
            handleFilterReports();
        }));
    }

    @FXML
    private void handleFilterReports() {
        String filter = statusFilterCombo.getValue();
        List<Report> filtered = allReports.stream()
                .filter(r -> filter == null || "Semua status".equals(filter)
                        || r.getStatus().name().equalsIgnoreCase(filter))
                .toList();
        reportsTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleCreateReport() {
        Facility facility = newFacilityCombo.getValue();
        if (facility == null) {
            return;
        }
        reportService.createReportAsync(
                        facility.getFacilityId(),
                        facility.getFacilityName(),
                        newTypeCombo.getValue(),
                        newDescriptionArea.getText())
                .whenComplete((created, err) -> AsyncUiRunner.runOnUi(() -> {
                    if (err != null) {
                        reportActionStatusLabel.setText("×  " + err.getMessage());
                        return;
                    }
                    newDescriptionArea.clear();
                    reportActionStatusLabel.setText("✓  Tiket audit baru ditambahkan.");
                    refreshReports();
                }));
    }

    private void selectReport(Report report) {
        this.selectedReport = report;
        selectedReportHeader.setText("#" + report.getReportId() + " · " + report.getFacilityName()
                + " (" + report.getStatus().getLabel() + ")");
        selectedReportDesc.setText(report.getDescription());
        adminNoteArea.setText(report.getAdminNote() != null ? report.getAdminNote() : "");
        updateStatusBtn.setDisable(false);

        reportService.getHistoryAsync(report.getReportId())
                .whenComplete((histories, err) -> AsyncUiRunner.runOnUi(() -> {
                    historyListBox.getChildren().clear();
                    if (err != null || histories == null || histories.isEmpty()) {
                        historyListBox.getChildren().add(new Label("Belum ada riwayat perubahan."));
                        return;
                    }
                    for (ReportStatusHistory h : histories) {
                        String oldTxt = h.getOldStatus() != null ? h.getOldStatus().getLabel() : "NEW";
                        Label entry = new Label("• " + oldTxt + " → " + h.getNewStatus().getLabel()
                                + (h.getNote() != null && !h.getNote().isBlank() ? " (" + h.getNote() + ")" : ""));
                        entry.getStyleClass().add("caption-text");
                        entry.setWrapText(true);
                        historyListBox.getChildren().add(entry);
                    }
                }));
    }

    @FXML
    private void handleUpdateStatus() {
        if (selectedReport == null) {
            return;
        }
        ReportStatus targetStatus = newStatusCombo.getValue();
        String note = adminNoteArea.getText();
        boolean publishFacility = publishOnResolveCheck.isSelected();

        reportService.updateReportStatusAsync(selectedReport.getReportId(), targetStatus, note, publishFacility)
                .whenComplete((updated, err) -> AsyncUiRunner.runOnUi(() -> {
                    if (err != null) {
                        reportActionStatusLabel.setText("×  " + err.getMessage());
                        return;
                    }
                    reportActionStatusLabel.setText("✓  Status laporan diperbarui ke " + updated.getStatus().getLabel());
                    refreshReports();
                    selectReport(updated);
                }));
    }
}
