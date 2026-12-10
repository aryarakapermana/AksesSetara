package com.aksessetara.api;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.CoordinateAccuracy;
import com.aksessetara.enums.DataConfidence;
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
        JsonArray arr = parseArray(json);
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            list.add(new FacilityCategory(
                    longVal(o, "category_id"),
                    str(o, "category_name"),
                    str(o, "description")
            ));
        }
        return list;
    }

    public static List<AccessibilityFeature> parseFeatures(String json) {
        List<AccessibilityFeature> list = new ArrayList<>();
        JsonArray arr = parseArray(json);
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            list.add(new AccessibilityFeature(
                    longVal(o, "feature_id"),
                    str(o, "feature_code"),
                    str(o, "feature_name"),
                    str(o, "description")
            ));
        }
        return list;
    }

    public static List<Facility> parseFacilities(String json) {
        List<Facility> list = new ArrayList<>();
        JsonArray arr = parseArray(json);
        for (JsonElement el : arr) {
            if (el.isJsonObject()) {
                list.add(parseFacility(el.getAsJsonObject()));
            }
        }
        return list;
    }

    public static Facility parseFacility(JsonObject o) {
        Facility f = new Facility();
        if (o == null) {
            return f;
        }
        f.setFacilityId(longVal(o, "facility_id"));
        f.setCategoryId(longVal(o, "category_id"));
        f.setFacilityName(str(o, "facility_name"));
        f.setAddress(str(o, "address"));
        f.setCity(str(o, "city"));
        f.setDescription(str(o, "description"));
        f.setPhone(str(o, "phone"));
        f.setLatitude(doubleVal(o, "latitude"));
        f.setLongitude(doubleVal(o, "longitude"));
        f.setPublicationStatus(PublicationStatus.fromString(str(o, "publication_status")));
        f.setDataConfidence(DataConfidence.fromString(str(o, "data_confidence")));
        f.setCoordinateAccuracy(CoordinateAccuracy.fromString(str(o, "coordinate_accuracy")));
        f.setLastVerifiedAt(str(o, "last_verified_at"));
        f.setCreatedAt(str(o, "created_at"));
        f.setUpdatedAt(str(o, "updated_at"));

        if (o.has("facility_categories") && o.get("facility_categories").isJsonObject()) {
            f.setCategoryName(str(o.getAsJsonObject("facility_categories"), "category_name"));
        }
        if (o.has("facility_accessibility") && o.get("facility_accessibility").isJsonArray()) {
            List<FacilityAccessibility> items = new ArrayList<>();
            for (JsonElement faEl : o.getAsJsonArray("facility_accessibility")) {
                if (!faEl.isJsonObject()) continue;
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
                        longVal(fa, "feature_id"),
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
        JsonArray arr = parseArray(json);
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            list.add(new PresencePoint(
                    str(o, "presence_id_hash"),
                    AccessibilityPreference.fromString(str(o, "accessibility_preference")),
                    doubleVal(o, "presence_lat"),
                    doubleVal(o, "presence_lng"),
                    AssistanceStatus.fromString(str(o, "assistance_status")),
                    str(o, "updated_at")
            ));
        }
        return list;
    }

    public static List<Report> parseReports(String json) {
        List<Report> list = new ArrayList<>();
        JsonArray arr = parseArray(json);
        for (JsonElement el : arr) {
            if (el.isJsonObject()) {
                list.add(parseReport(el.getAsJsonObject()));
            }
        }
        return list;
    }

    public static Report parseReport(JsonObject o) {
        Report r = new Report();
        if (o == null) {
            return r;
        }
        r.setReportId(longVal(o, "report_id"));
        r.setUserId(str(o, "user_id"));
        r.setFacilityId(longVal(o, "facility_id"));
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
        JsonArray arr = parseArray(json);
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            ReportStatusHistory h = new ReportStatusHistory();
            h.setHistoryId(longVal(o, "history_id"));
            h.setReportId(longVal(o, "report_id"));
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

    public static JsonArray parseArray(String json) {
        if (json == null || json.isBlank()) {
            return new JsonArray();
        }
        JsonElement el = JsonParser.parseString(json);
        return el.isJsonArray() ? el.getAsJsonArray() : new JsonArray();
    }

    public static long longVal(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return 0L;
        }
        return obj.get(key).getAsLong();
    }

    public static double doubleVal(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return 0.0;
        }
        return obj.get(key).getAsDouble();
    }

    public static String str(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return "";
        }
        return obj.get(key).getAsString();
    }
}
