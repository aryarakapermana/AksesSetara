package com.aksessetara.model;

import com.aksessetara.enums.ReportStatus;

/**
 * Audit trail entry recording each Admin status transition on a report.
 */
public class ReportStatusHistory {

    private long historyId;
    private long reportId;
    private String changedBy;
    private ReportStatus oldStatus;
    private ReportStatus newStatus;
    private String note;
    private String changedAt;

    public ReportStatusHistory() {
    }

    public long getHistoryId() {
        return historyId;
    }

    public void setHistoryId(long historyId) {
        this.historyId = historyId;
    }

    public long getReportId() {
        return reportId;
    }

    public void setReportId(long reportId) {
        this.reportId = reportId;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public ReportStatus getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(ReportStatus oldStatus) {
        this.oldStatus = oldStatus;
    }

    public ReportStatus getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(ReportStatus newStatus) {
        this.newStatus = newStatus;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(String changedAt) {
        this.changedAt = changedAt;
    }
}
