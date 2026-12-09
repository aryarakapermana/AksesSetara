package com.aksessetara.repository.supabase;

import com.aksessetara.api.ApiException;
import com.aksessetara.api.JsonUtil;
import com.aksessetara.api.SupabaseHttpClient;
import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.Report;
import com.aksessetara.model.ReportStatusHistory;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.fallback.SimulationReportRepository;
import com.aksessetara.repository.interfaces.ReportRepository;
import com.aksessetara.service.SessionManager;

import java.util.List;
import java.util.Map;

/**
 * Supabase PostgREST + RPC implementation of Admin-only ReportRepository.
 */
public class SupabaseReportRepository implements ReportRepository {

    private final SupabaseHttpClient http;
    private final SessionManager sessionManager;
    private final SimulationReportRepository fallback;

    public SupabaseReportRepository(SupabaseHttpClient http,
                                    SessionManager sessionManager,
                                    SimulationReportRepository fallback) {
        this.http = http;
        this.sessionManager = sessionManager;
        this.fallback = fallback;
    }

    private String token() {
        return sessionManager.getCurrentSession().map(UserSession::getAccessToken).orElse("");
    }

    @Override
    public List<Report> findAllReports() {
        try {
            String resp = http.get("/rest/v1/reports?select=*,facilities(facility_name)&order=created_at.desc", token());
            return JsonUtil.parseReports(resp);
        } catch (ApiException e) {
            return fallback.findAllReports();
        }
    }

    @Override
    public Report createReport(Report report) {
        String body = JsonUtil.gson().toJson(Map.of(
                "user_id", report.getUserId(),
                "facility_id", report.getFacilityId(),
                "report_type", report.getReportType(),
                "description", report.getDescription(),
                "status", report.getStatus().name()
        ));
        String resp = http.post("/rest/v1/reports", body, token(), "return=representation");
        List<Report> created = JsonUtil.parseReports(resp);
        return created.isEmpty() ? report : created.get(0);
    }

    @Override
    public Report updateReportStatus(long reportId, String adminUserId, ReportStatus newStatus,
                                     String note, boolean publishFacility) {
        String body = JsonUtil.gson().toJson(Map.of(
                "p_report_id", reportId,
                "p_new_status", newStatus.name(),
                "p_note", note != null ? note : "",
                "p_publish_facility", publishFacility
        ));
        String resp = http.post("/rest/v1/rpc/update_admin_report_status", body, token(), null);
        return JsonUtil.parseReport(com.google.gson.JsonParser.parseString(resp).getAsJsonObject());
    }

    @Override
    public List<ReportStatusHistory> findHistoryByReportId(long reportId) {
        try {
            String resp = http.get("/rest/v1/report_status_history?report_id=eq." + reportId
                    + "&order=changed_at.desc", token());
            return JsonUtil.parseReportHistories(resp);
        } catch (ApiException e) {
            return fallback.findHistoryByReportId(reportId);
        }
    }
}
