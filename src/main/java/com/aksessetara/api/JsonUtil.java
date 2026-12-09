package com.aksessetara.api;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.model.Report;
import com.aksessetara.model.ReportStatusHistory;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON serialization/deserialization helpers for Supabase PostgREST payloads.
 */
public final class JsonUtil {

    private static final Gson GSON = new Gson();

    private JsonUtil() {
    }

    public static Gson gson() {
        return GSON;
    }

    public static List<FacilityCategory> parseCategories(String json) {
        List<FacilityCategory> list = new ArrayList<>();
        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            list.add(new FacilityCategory(
                    o.get("category_id").getAsLong(),
                    str(o, "category_name"),
                    str(o, "description")
            ));
        }
        return list;
    }

    public static List<AccessibilityFeature> parseFeatures(String json) {
        List<AccessibilityFeature> list = new ArrayList<>();
        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            list.add(new AccessibilityFeature(
                    o.get("feature_id").getAsLong(),
                    str(o, "feature_code"),
                    str(o, "feature_name"),
                    str(o, "description")
            ));
        }
        return list;
    }

    public static List<Facility> parseFacilities(String json) {
        List<Facility> list = new ArrayList<>();
        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement el : arr) {
            list.add(parseFacility(el.getAsJsonObject()));
        }
        return list;
    }

    public static Facility parseFacility(JsonObject o) {
        Facility f = new Facility();
        f.setFacilityId(o.get("facility_id").getAsLong());
        f.setCategoryId(o.get("category_id").getAsLong());
        f.setFacilityName(str(o, "facility_name"));
        f.setAddress(str(o, "address"));
        f.setCity(str(o, "city"));
        f.setDescription(str(o, "description"));
        f.setPhone(str(o, "phone"));
        f.setLatitude(o.has("latitude") && !o.get("latitude").isJsonNull() ? o.get("latitude").getAsDouble() : 0.0);
        f.setLongitude(o.has("longitude") && !o.get("longitude").isJsonNull() ? o.get("longitude").getAsDouble() : 0.0);
        f.setPublicationStatus(PublicationStatus.fromString(str(o, "publication_status")));
        f.setCreatedAt(str(o, "created_at"));
        f.setUpdatedAt(str(o, "updated_at"));

        if (o.has("facility_categories") && o.get("facility_categories").isJsonObject()) {
            f.setCategoryName(str(o.getAsJsonObject("facility_categories"), "category_name"));
        }
        if (o.has("facility_accessibility") && o.get("facility_accessibility").isJsonArray()) {
            List<FacilityAccessibility> items = new ArrayList<>();
            for (JsonElement faEl : o.getAsJsonArray("facility_accessibility")) {
                JsonObject fa = faEl.getAsJsonObject();
                String code = "";
                String name = "";
                if (fa.has("accessibility_features") && fa.get("accessibility_features").isJsonObject()) {
                    JsonObject feat = fa.getAsJsonObject("accessibility_features");
                    code = str(feat, "feature_code");
                    name = str(feat, "feature_name");
                }
                items.add(new FacilityAccessibility(
                        f.getFacilityId(),
                        fa.get("feature_id").getAsLong(),
                        code,
                        name,
                        AvailabilityStatus.fromString(str(fa, "availability")),
                        str(fa, "notes")
                ));
            }
            f.setAccessibilityItems(items);
        }
        return f;
    }

    public static List<PresencePoint> parsePresencePoints(String json) {
        List<PresencePoint> list = new ArrayList<>();
        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            list.add(new PresencePoint(
                    str(o, "presence_id_hash"),
                    AccessibilityPreference.fromString(str(o, "accessibility_preference")),
                    o.get("presence_lat").getAsDouble(),
                    o.get("presence_lng").getAsDouble(),
                    AssistanceStatus.fromString(str(o, "assistance_status")),
                    str(o, "updated_at")
            ));
        }
        return list;
    }

    public static List<Report> parseReports(String json) {
        List<Report> list = new ArrayList<>();
        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement el : arr) {
            list.add(parseReport(el.getAsJsonObject()));
        }
        return list;
    }

    public static Report parseReport(JsonObject o) {
        Report r = new Report();
        r.setReportId(o.get("report_id").getAsLong());
        r.setUserId(str(o, "user_id"));
        r.setFacilityId(o.get("facility_id").getAsLong());
        if (o.has("facilities") && o.get("facilities").isJsonObject()) {
            r.setFacilityName(str(o.getAsJsonObject("facilities"), "facility_name"));
        }
        r.setReportType(str(o, "report_type"));
        r.setDescription(str(o, "description"));
        r.setStatus(ReportStatus.fromString(str(o, "status")));
        r.setAdminNote(str(o, "admin_note"));
        r.setReviewedBy(str(o, "reviewed_by"));
        r.setCreatedAt(str(o, "created_at"));
        r.setUpdatedAt(str(o, "updated_at"));
        return r;
    }

    public static List<ReportStatusHistory> parseReportHistories(String json) {
        List<ReportStatusHistory> list = new ArrayList<>();
        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            ReportStatusHistory h = new ReportStatusHistory();
            h.setHistoryId(o.get("history_id").getAsLong());
            h.setReportId(o.get("report_id").getAsLong());
            h.setChangedBy(str(o, "changed_by"));
            h.setOldStatus(o.has("old_status") && !o.get("old_status").isJsonNull()
                    ? ReportStatus.fromString(str(o, "old_status")) : null);
            h.setNewStatus(ReportStatus.fromString(str(o, "new_status")));
            h.setNote(str(o, "note"));
            h.setChangedAt(str(o, "changed_at"));
            list.add(h);
        }
        return list;
    }

    public static String str(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return "";
        }
        return obj.get(key).getAsString();
    }
}
