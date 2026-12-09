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

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.util.HashMap;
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
        Map<String, Object> payload = new HashMap<>();
        payload.put("user_id", report.getUserId() != null ? report.getUserId() : "");
        payload.put("facility_id", report.getFacilityId());
        payload.put("report_type", report.getReportType() != null ? report.getReportType() : "AUDIT_LAPANGAN");
        payload.put("description", report.getDescription() != null ? report.getDescription() : "");
        payload.put("status", report.getStatus() != null ? report.getStatus().name() : ReportStatus.SUBMITTED.name());

        String resp = http.post("/rest/v1/reports", JsonUtil.gson().toJson(payload), token(), "return=representation");
        List<Report> created = JsonUtil.parseReports(resp);
        Report saved = created.isEmpty() ? report : created.get(0);
        if ((saved.getFacilityName() == null || saved.getFacilityName().isBlank()) && report.getFacilityName() != null) {
            saved.setFacilityName(report.getFacilityName());
        }
        return saved;
    }

    @Override
    public Report updateReportStatus(long reportId, String adminUserId, ReportStatus newStatus,
                                     String note, boolean publishFacility) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("p_report_id", reportId);
        payload.put("p_new_status", newStatus.name());
        payload.put("p_note", note != null ? note : "");
        payload.put("p_publish_facility", publishFacility);

        String resp = http.post("/rest/v1/rpc/update_admin_report_status",
                JsonUtil.gson().toJson(payload), token(), null);
        JsonElement parsed = JsonParser.parseString(resp);
        if (parsed.isJsonArray() && !parsed.getAsJsonArray().isEmpty() && parsed.getAsJsonArray().get(0).isJsonObject()) {
            return JsonUtil.parseReport(parsed.getAsJsonArray().get(0).getAsJsonObject());
        }
        return JsonUtil.parseReport(parsed.getAsJsonObject());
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
