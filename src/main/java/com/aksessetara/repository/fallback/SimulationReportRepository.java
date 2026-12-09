package com.aksessetara.repository.fallback;

import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.Report;
import com.aksessetara.model.ReportStatusHistory;
import com.aksessetara.repository.interfaces.ReportRepository;

import java.util.List;

public class SimulationReportRepository implements ReportRepository {

    private final SimulationDataStore store;

    public SimulationReportRepository(SimulationDataStore store) {
        this.store = store;
    }

    @Override
    public List<Report> findAllReports() {
        return store.getReports();
    }

    @Override
    public Report createReport(Report report) {
        Report saved = store.saveReport(report);
        ReportStatusHistory history = new ReportStatusHistory();
        history.setReportId(saved.getReportId());
        history.setChangedBy(saved.getUserId());
        history.setOldStatus(null);
        history.setNewStatus(saved.getStatus());
        history.setNote("Tiket audit dibuat oleh Admin.");
        store.addHistory(history);
        return saved;
    }

    @Override
    public Report updateReportStatus(long reportId,
                                     String adminUserId,
                                     ReportStatus newStatus,
                                     String note,
                                     boolean publishFacility) {
        Report target = store.getReports().stream()
                .filter(r -> r.getReportId() == reportId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Laporan tidak ditemukan."));

        ReportStatus oldStatus = target.getStatus();
        target.setStatus(newStatus);
        target.setAdminNote(note);
        target.setReviewedBy(adminUserId);
        store.saveReport(target);

        ReportStatusHistory history = new ReportStatusHistory();
        history.setReportId(reportId);
        history.setChangedBy(adminUserId);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setNote(note);
        store.addHistory(history);

        if (publishFacility && newStatus == ReportStatus.RESOLVED) {
            store.getFacilities().stream()
                    .filter(f -> f.getFacilityId() == target.getFacilityId())
                    .findFirst()
                    .ifPresent(f -> {
                        f.setPublicationStatus(PublicationStatus.PUBLISHED);
                        store.saveFacility(f);
                    });
        }
        return target;
    }

    @Override
    public List<ReportStatusHistory> findHistoryByReportId(long reportId) {
        return store.getHistoriesForReport(reportId);
    }
}
