package com.aksessetara.repository.interfaces;

import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.model.AccessibilityFeature;

import java.util.List;
import java.util.Optional;

public interface FacilityRepository {

    List<Facility> findAll(boolean includeUnpublished);

    Optional<Facility> findById(long facilityId);

    Facility save(Facility facility);

    void deleteById(long facilityId);

    List<FacilityCategory> findAllCategories();

    FacilityCategory saveCategory(FacilityCategory category);

    void deleteCategory(long categoryId);

    List<AccessibilityFeature> findAllFeatures();

    AccessibilityFeature saveFeature(AccessibilityFeature feature);

    void deleteFeature(long featureId);

    default boolean isUsingOfflineFallback() {
        return false;
    }
}
