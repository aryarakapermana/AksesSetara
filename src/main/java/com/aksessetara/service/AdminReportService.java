package com.aksessetara.service;

import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.Report;
import com.aksessetara.model.ReportStatusHistory;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.interfaces.ReportRepository;
import com.aksessetara.util.AsyncUiRunner;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Admin-only service for field audit & verification reports (strictly restricted to ADMIN role).
 */
public class AdminReportService {

    private final ReportRepository reportRepository;
    private final SessionManager sessionManager;

    public AdminReportService(ReportRepository reportRepository, SessionManager sessionManager) {
        this.reportRepository = reportRepository;
        this.sessionManager = sessionManager;
    }

    private User requireAdmin() {
        UserSession session = sessionManager.getCurrentSession()
                .orElseThrow(() -> new SecurityException("Sesi login diperlukan."));
        User user = session.getUser();
        if (user == null || !user.isAdmin()) {
            throw new SecurityException("Akses ditolak: fitur Laporan & Audit hanya untuk Admin.");
        }
        return user;
    }

    public CompletableFuture<List<Report>> getAllReportsAsync() {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            return reportRepository.findAllReports();
        });
    }

    public CompletableFuture<Report> createReportAsync(long facilityId, String facilityName,
                                                       String reportType, String description) {
        return AsyncUiRunner.supplyAsync(() -> {
            User admin = requireAdmin();
            if (description == null || description.isBlank()) {
                throw new IllegalArgumentException("Deskripsi laporan audit wajib diisi.");
            }
            Report report = new Report();
            report.setUserId(admin.getUserId());
            report.setFacilityId(facilityId);
            report.setFacilityName(facilityName);
            report.setReportType(reportType != null && !reportType.isBlank() ? reportType : "AUDIT_LAPANGAN");
            report.setDescription(description.trim());
            report.setStatus(ReportStatus.SUBMITTED);
            return reportRepository.createReport(report);
        });
    }

    public CompletableFuture<Report> updateReportStatusAsync(long reportId,
                                                             ReportStatus newStatus,
                                                             String note,
                                                             boolean publishFacility) {
        return AsyncUiRunner.supplyAsync(() -> {
            User admin = requireAdmin();
            if (newStatus == null) {
                throw new IllegalArgumentException("Status baru wajib dipilih.");
            }
            return reportRepository.updateReportStatus(
                    reportId,
                    admin.getUserId(),
                    newStatus,
                    note != null ? note.trim() : "",
                    publishFacility
            );
        });
    }

    public CompletableFuture<List<ReportStatusHistory>> getHistoryAsync(long reportId) {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            return reportRepository.findHistoryByReportId(reportId);
        });
    }
}
