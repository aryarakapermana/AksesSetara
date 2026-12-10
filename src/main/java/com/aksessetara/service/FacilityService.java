package com.aksessetara.service;

import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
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
    private final SessionManager sessionManager;

    public FacilityService(FacilityRepository facilityRepository) {
        this(facilityRepository, null);
    }

    public FacilityService(FacilityRepository facilityRepository, SessionManager sessionManager) {
        this.facilityRepository = facilityRepository;
        this.sessionManager = sessionManager;
    }

    private void requireAdmin() {
        if (sessionManager == null) {
            return;
        }
        UserSession session = sessionManager.getCurrentSession()
                .orElseThrow(() -> new SecurityException("Sesi login diperlukan."));
        User user = session.getUser();
        if (user == null || !user.isAdmin()) {
            throw new SecurityException("Akses ditolak: pengelolaan fasilitas hanya untuk Admin.");
        }
    }

    public CompletableFuture<List<Facility>> getPublishedFacilitiesAsync() {
        return AsyncUiRunner.supplyAsync(() -> facilityRepository.findAll(false));
    }

    public boolean isUsingOfflineFallback() {
        return facilityRepository.isUsingOfflineFallback();
    }

    public CompletableFuture<List<Facility>> getAllFacilitiesAdminAsync() {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            return facilityRepository.findAll(true);
        });
    }

    public CompletableFuture<Optional<Facility>> findByIdAsync(long id) {
        return AsyncUiRunner.supplyAsync(() -> facilityRepository.findById(id));
    }

    public CompletableFuture<Facility> saveFacilityAsync(Facility facility) {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            if (facility == null || facility.getFacilityName() == null || facility.getFacilityName().isBlank()) {
                throw new IllegalArgumentException("Nama fasilitas wajib diisi.");
            }
            if (Double.isNaN(facility.getLatitude()) || facility.getLatitude() < -90.0 || facility.getLatitude() > 90.0) {
                throw new IllegalArgumentException("Garis Lintang harus berada di rentang -90 hingga 90.");
            }
            if (Double.isNaN(facility.getLongitude()) || facility.getLongitude() < -180.0 || facility.getLongitude() > 180.0) {
                throw new IllegalArgumentException("Garis Bujur harus berada di rentang -180 hingga 180.");
            }
            facility.setFacilityName(facility.getFacilityName().trim());
            if (facility.getCity() == null || facility.getCity().isBlank()) {
                facility.setCity("Jakarta Pusat");
            } else {
                facility.setCity(facility.getCity().trim());
            }
            if (facility.getAddress() == null || facility.getAddress().isBlank()) {
                facility.setAddress(facility.getCity());
            } else {
                facility.setAddress(facility.getAddress().trim());
            }
            return facilityRepository.save(facility);
        });
    }

    public CompletableFuture<Void> deleteFacilityAsync(long facilityId) {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            facilityRepository.deleteById(facilityId);
            return null;
        });
    }

    public CompletableFuture<List<FacilityCategory>> getCategoriesAsync() {
        return AsyncUiRunner.supplyAsync(facilityRepository::findAllCategories);
    }

    public CompletableFuture<FacilityCategory> saveCategoryAsync(FacilityCategory category) {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            if (category == null || category.getCategoryName() == null || category.getCategoryName().isBlank()) {
                throw new IllegalArgumentException("Nama kategori wajib diisi.");
            }
            category.setCategoryName(category.getCategoryName().trim());
            return facilityRepository.saveCategory(category);
        });
    }

    public CompletableFuture<Void> deleteCategoryAsync(long categoryId) {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            facilityRepository.deleteCategory(categoryId);
            return null;
        });
    }

    public CompletableFuture<List<AccessibilityFeature>> getFeaturesAsync() {
        return AsyncUiRunner.supplyAsync(facilityRepository::findAllFeatures);
    }

    public CompletableFuture<AccessibilityFeature> saveFeatureAsync(AccessibilityFeature feature) {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
            if (feature == null || feature.getFeatureCode() == null || feature.getFeatureCode().isBlank()) {
                throw new IllegalArgumentException("Kode fitur aksesibilitas wajib diisi.");
            }
            if (feature.getFeatureName() == null || feature.getFeatureName().isBlank()) {
                throw new IllegalArgumentException("Nama fitur aksesibilitas wajib diisi.");
            }
            feature.setFeatureCode(feature.getFeatureCode().trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
            feature.setFeatureName(feature.getFeatureName().trim());
            return facilityRepository.saveFeature(feature);
        });
    }

    public CompletableFuture<Void> deleteFeatureAsync(long featureId) {
        return AsyncUiRunner.supplyAsync(() -> {
            requireAdmin();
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
