package com.aksessetara.repository.interfaces;

import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.Report;
import com.aksessetara.model.ReportStatusHistory;

import java.util.List;

public interface ReportRepository {

    List<Report> findAllReports();

    Report createReport(Report report);

    Report updateReportStatus(long reportId,
                              String adminUserId,
                              ReportStatus newStatus,
                              String note,
                              boolean publishFacility);

    List<ReportStatusHistory> findHistoryByReportId(long reportId);
}
