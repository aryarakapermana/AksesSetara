package com.aksessetara.service;

import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.repository.interfaces.FacilityRepository;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Business logic for querying, filtering, sorting, and managing public facilities.
 */
public class FacilityService {

    private final FacilityRepository facilityRepository;

    public FacilityService(FacilityRepository facilityRepository) {
        this.facilityRepository = facilityRepository;
    }

    public CompletableFuture<List<Facility>> getPublishedFacilitiesAsync() {
        return AsyncUiRunner.supplyAsync(() -> facilityRepository.findAll(false));
    }

    public CompletableFuture<List<Facility>> getAllFacilitiesAdminAsync() {
        return AsyncUiRunner.supplyAsync(() -> facilityRepository.findAll(true));
    }

    public CompletableFuture<Optional<Facility>> findByIdAsync(long id) {
        return AsyncUiRunner.supplyAsync(() -> facilityRepository.findById(id));
    }

    public CompletableFuture<Facility> saveFacilityAsync(Facility facility) {
        return AsyncUiRunner.supplyAsync(() -> {
            if (facility.getFacilityName() == null || facility.getFacilityName().isBlank()) {
                throw new IllegalArgumentException("Nama fasilitas wajib diisi.");
            }
            if (facility.getAddress() == null || facility.getAddress().isBlank()) {
                facility.setAddress(facility.getCity() != null ? facility.getCity() : "Jakarta Pusat");
            }
            return facilityRepository.save(facility);
        });
    }

    public CompletableFuture<Void> deleteFacilityAsync(long facilityId) {
        return AsyncUiRunner.supplyAsync(() -> {
            facilityRepository.deleteById(facilityId);
            return null;
        });
    }

    public CompletableFuture<List<FacilityCategory>> getCategoriesAsync() {
        return AsyncUiRunner.supplyAsync(facilityRepository::findAllCategories);
    }

    public CompletableFuture<FacilityCategory> saveCategoryAsync(FacilityCategory category) {
        return AsyncUiRunner.supplyAsync(() -> {
            if (category.getCategoryName() == null || category.getCategoryName().isBlank()) {
                throw new IllegalArgumentException("Nama kategori wajib diisi.");
            }
            return facilityRepository.saveCategory(category);
        });
    }

    public CompletableFuture<Void> deleteCategoryAsync(long categoryId) {
        return AsyncUiRunner.supplyAsync(() -> {
            facilityRepository.deleteCategory(categoryId);
            return null;
        });
    }

    public CompletableFuture<List<AccessibilityFeature>> getFeaturesAsync() {
        return AsyncUiRunner.supplyAsync(facilityRepository::findAllFeatures);
    }

    public CompletableFuture<AccessibilityFeature> saveFeatureAsync(AccessibilityFeature feature) {
        return AsyncUiRunner.supplyAsync(() -> {
            if (feature.getFeatureName() == null || feature.getFeatureName().isBlank()) {
                throw new IllegalArgumentException("Nama fitur aksesibilitas wajib diisi.");
            }
            return facilityRepository.saveFeature(feature);
        });
    }

    public CompletableFuture<Void> deleteFeatureAsync(long featureId) {
        return AsyncUiRunner.supplyAsync(() -> {
            facilityRepository.deleteFeature(featureId);
            return null;
        });
    }

    public List<Facility> filterAndSortByDistance(List<Facility> source,
                                                  String searchQuery,
                                                  String categoryFilter,
                                                  String cityFilter,
                                                  Set<String> requiredFeatureCodes,
                                                  double originLat,
                                                  double originLng) {
        String query = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";
        return source.stream()
                .filter(f -> query.isEmpty()
                        || (f.getFacilityName() != null && f.getFacilityName().toLowerCase(Locale.ROOT).contains(query))
                        || (f.getAddress() != null && f.getAddress().toLowerCase(Locale.ROOT).contains(query)))
                .filter(f -> categoryFilter == null || categoryFilter.isBlank()
                        || "Semua kategori".equalsIgnoreCase(categoryFilter)
                        || categoryFilter.equalsIgnoreCase(f.getCategoryName()))
                .filter(f -> cityFilter == null || cityFilter.isBlank()
                        || "Semua kota".equalsIgnoreCase(cityFilter)
                        || cityFilter.equalsIgnoreCase(f.getCity()))
                .filter(f -> requiredFeatureCodes == null || requiredFeatureCodes.isEmpty()
                        || requiredFeatureCodes.stream().allMatch(f::hasAvailableFeature))
                .sorted(Comparator.comparingDouble(
                        f -> DistanceCalculator.distanceMeters(originLat, originLng, f.getLatitude(), f.getLongitude())))
                .toList();
    }
}
