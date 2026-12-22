package com.aksessetara.repository.supabase;

import com.aksessetara.api.ApiException;
import com.aksessetara.api.JsonUtil;
import com.aksessetara.api.SupabaseHttpClient;
import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.fallback.SimulationFacilityRepository;
import com.aksessetara.repository.interfaces.FacilityRepository;
import com.aksessetara.service.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Supabase PostgREST implementation of FacilityRepository with offline simulation fallback.
 */
public class SupabaseFacilityRepository implements FacilityRepository {

    private final SupabaseHttpClient http;
    private final SessionManager sessionManager;
    private final SimulationFacilityRepository fallback;
    private volatile boolean offlineFallbackActive;

    public SupabaseFacilityRepository(SupabaseHttpClient http,
                                      SessionManager sessionManager,
                                      SimulationFacilityRepository fallback) {
        this.http = http;
        this.sessionManager = sessionManager;
        this.fallback = fallback;
    }

    private String token() {
        return sessionManager.getCurrentSession().map(UserSession::getAccessToken).orElse("");
    }

    private String getWithPublicFallback(String path, boolean allowAnonRetry) {
        String userToken = token();
        try {
            return http.get(path, userToken);
        } catch (ApiException e) {
            if (allowAnonRetry && e.getStatusCode() == 401 && !userToken.isBlank()) {
                return http.get(path, "");
            }
            throw e;
        }
    }

    @Override
    public List<Facility> findAll(boolean includeUnpublished) {
        try {
            String filter = includeUnpublished ? "" : "&publication_status=eq.PUBLISHED";
            String path = "/rest/v1/facilities?select=*,facility_categories(category_name),"
                    + "facility_accessibility(feature_id,availability,notes,accessibility_features(feature_code,feature_name))"
                    + filter;
            String resp = getWithPublicFallback(path, true);
            offlineFallbackActive = false;
            return JsonUtil.parseFacilities(resp);
        } catch (ApiException e) {
            offlineFallbackActive = true;
            return fallback.findAll(includeUnpublished);
        }
    }

    @Override
    public Optional<Facility> findById(long facilityId) {
        try {
            String path = "/rest/v1/facilities?facility_id=eq." + facilityId
                    + "&select=*,facility_categories(category_name),"
                    + "facility_accessibility(feature_id,availability,notes,accessibility_features(feature_code,feature_name))";
            String resp = getWithPublicFallback(path, true);
            List<Facility> list = JsonUtil.parseFacilities(resp);
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        } catch (ApiException e) {
            return fallback.findById(facilityId);
        }
    }

    @Override
    public Facility save(Facility facility) {
        Map<String, Object> body = new HashMap<>();
        body.put("category_id", facility.getCategoryId());
        body.put("facility_name", facility.getFacilityName());
        body.put("address", facility.getAddress());
        body.put("city", facility.getCity());
        body.put("description", facility.getDescription() != null ? facility.getDescription() : "");
        body.put("phone", facility.getPhone() != null ? facility.getPhone() : "");
        body.put("latitude", facility.getLatitude());
        body.put("longitude", facility.getLongitude());
        body.put("publication_status", facility.getPublicationStatus().name());
        body.put("data_confidence", facility.resolveDataConfidence().name());
        body.put("coordinate_accuracy", facility.getCoordinateAccuracy().name());
        if (facility.getLastVerifiedAt() != null && !facility.getLastVerifiedAt().isBlank()) {
            body.put("last_verified_at", facility.getLastVerifiedAt());
        }

        String resp;
        if (facility.getFacilityId() <= 0) {
            resp = http.post("/rest/v1/facilities", JsonUtil.gson().toJson(body), token(), "return=representation");
        } else {
            resp = http.patch("/rest/v1/facilities?facility_id=eq." + facility.getFacilityId(),
                    JsonUtil.gson().toJson(body), token(), "return=representation");
        }
        List<Facility> savedList = JsonUtil.parseFacilities(resp);
        Facility saved = savedList.isEmpty() ? facility : savedList.get(0);
        if ((saved.getCategoryName() == null || saved.getCategoryName().isBlank())
                && facility.getCategoryName() != null) {
            saved.setCategoryName(facility.getCategoryName());
        }

        if (facility.getAccessibilityItems() != null && !facility.getAccessibilityItems().isEmpty()) {
            List<Map<String, Object>> matrix = new ArrayList<>();
            for (FacilityAccessibility item : facility.getAccessibilityItems()) {
                Map<String, Object> row = new HashMap<>();
                row.put("facility_id", saved.getFacilityId());
                row.put("feature_id", item.getFeatureId());
                row.put("availability", item.getAvailability() != null ? item.getAvailability().name() : "UNKNOWN");
                row.put("notes", item.getNotes() != null ? item.getNotes() : "");
                matrix.add(row);
            }
            http.post("/rest/v1/facility_accessibility?on_conflict=facility_id,feature_id",
                    JsonUtil.gson().toJson(matrix), token(), "resolution=merge-duplicates");
            saved.setAccessibilityItems(facility.getAccessibilityItems());
        }
        return saved;
    }

    @Override
    public void deleteById(long facilityId) {
        http.delete("/rest/v1/facilities?facility_id=eq." + facilityId, token());
    }

    @Override
    public List<FacilityCategory> findAllCategories() {
        try {
            return JsonUtil.parseCategories(getWithPublicFallback("/rest/v1/facility_categories?order=category_id.asc", true));
        } catch (ApiException e) {
            return fallback.findAllCategories();
        }
    }

    @Override
    public FacilityCategory saveCategory(FacilityCategory category) {
        Map<String, Object> body = new HashMap<>();
        body.put("category_name", category.getCategoryName() != null ? category.getCategoryName() : "");
        body.put("description", category.getDescription() != null ? category.getDescription() : "");
        String resp = category.getCategoryId() <= 0
                ? http.post("/rest/v1/facility_categories", JsonUtil.gson().toJson(body), token(), "return=representation")
                : http.patch("/rest/v1/facility_categories?category_id=eq." + category.getCategoryId(),
                JsonUtil.gson().toJson(body), token(), "return=representation");
        List<FacilityCategory> saved = JsonUtil.parseCategories(resp);
        return saved.isEmpty() ? category : saved.get(0);
    }

    @Override
    public void deleteCategory(long categoryId) {
        http.delete("/rest/v1/facility_categories?category_id=eq." + categoryId, token());
    }

    @Override
    public List<AccessibilityFeature> findAllFeatures() {
        try {
            return JsonUtil.parseFeatures(getWithPublicFallback("/rest/v1/accessibility_features?order=feature_id.asc", true));
        } catch (ApiException e) {
            return fallback.findAllFeatures();
        }
    }

    @Override
    public AccessibilityFeature saveFeature(AccessibilityFeature feature) {
        Map<String, Object> body = new HashMap<>();
        body.put("feature_code", feature.getFeatureCode() != null ? feature.getFeatureCode() : "");
        body.put("feature_name", feature.getFeatureName() != null ? feature.getFeatureName() : "");
        body.put("description", feature.getDescription() != null ? feature.getDescription() : "");
        String resp = feature.getFeatureId() <= 0
                ? http.post("/rest/v1/accessibility_features", JsonUtil.gson().toJson(body), token(), "return=representation")
                : http.patch("/rest/v1/accessibility_features?feature_id=eq." + feature.getFeatureId(),
                JsonUtil.gson().toJson(body), token(), "return=representation");
        List<AccessibilityFeature> saved = JsonUtil.parseFeatures(resp);
        return saved.isEmpty() ? feature : saved.get(0);
    }

    @Override
    public void deleteFeature(long featureId) {
        http.delete("/rest/v1/accessibility_features?feature_id=eq." + featureId, token());
    }

    @Override
    public boolean isUsingOfflineFallback() {
        return offlineFallbackActive;
    }
}
