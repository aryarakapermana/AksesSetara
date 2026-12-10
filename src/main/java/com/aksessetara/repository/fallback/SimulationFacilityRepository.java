package com.aksessetara.repository.fallback;

import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.repository.interfaces.FacilityRepository;

import java.util.List;
import java.util.Optional;

public class SimulationFacilityRepository implements FacilityRepository {

    private final SimulationDataStore store;

    public SimulationFacilityRepository(SimulationDataStore store) {
        this.store = store;
    }

    @Override
    public List<Facility> findAll(boolean includeUnpublished) {
        List<Facility> all = store.getFacilities();
        if (includeUnpublished) {
            return all;
        }
        return all.stream()
                .filter(f -> f.getPublicationStatus() == PublicationStatus.PUBLISHED)
                .toList();
    }

    @Override
    public Optional<Facility> findById(long facilityId) {
        return store.getFacilities().stream()
                .filter(f -> f.getFacilityId() == facilityId)
                .findFirst();
    }

    @Override
    public Facility save(Facility facility) {
        return store.saveFacility(facility);
    }

    @Override
    public void deleteById(long facilityId) {
        store.deleteFacility(facilityId);
    }

    @Override
    public List<FacilityCategory> findAllCategories() {
        return store.getCategories();
    }

    @Override
    public FacilityCategory saveCategory(FacilityCategory category) {
        return store.saveCategory(category);
    }

    @Override
    public void deleteCategory(long categoryId) {
        store.deleteCategory(categoryId);
    }

    @Override
    public List<AccessibilityFeature> findAllFeatures() {
        return store.getFeatures();
    }

    @Override
    public AccessibilityFeature saveFeature(AccessibilityFeature feature) {
        return store.saveFeature(feature);
    }

    @Override
    public void deleteFeature(long featureId) {
        store.deleteFeature(featureId);
    }

    @Override
    public boolean isUsingOfflineFallback() {
        return true;
    }
}
