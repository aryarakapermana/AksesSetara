package com.aksessetara.service;

import com.aksessetara.api.OsmApiClient;
import com.aksessetara.config.AppConfig;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.repository.interfaces.FacilityRepository;
import com.aksessetara.repository.interfaces.PresenceRepository;
import com.aksessetara.util.AsyncUiRunner;
import com.aksessetara.util.DistanceCalculator;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Coordinates interactive map layers (accessible facilities + disability presence points),
 * OSRM routing, and city/user reference coordinates.
 */
public class MapService {

    public record MapSnapshot(List<Facility> facilities,
                              List<PresencePoint> presencePoints,
                              Facility nearestFacility,
                              double nearestDistanceMeters,
                              boolean offlineFallback) {
    }

    public static final Map<String, double[]> CITY_PRESETS = createCityPresets();

    private final FacilityRepository facilityRepository;
    private final PresenceRepository presenceRepository;
    private final OsmApiClient osmApiClient;

    private double userLatitude = AppConfig.DEFAULT_LATITUDE;
    private double userLongitude = AppConfig.DEFAULT_LONGITUDE;
    private String selectedCity = AppConfig.DEFAULT_CITY;

    public MapService(FacilityRepository facilityRepository,
                      PresenceRepository presenceRepository,
                      OsmApiClient osmApiClient) {
        this.facilityRepository = facilityRepository;
        this.presenceRepository = presenceRepository;
        this.osmApiClient = osmApiClient;
    }

    private static Map<String, double[]> createCityPresets() {
        Map<String, double[]> presets = new LinkedHashMap<>();
        presets.put("Jakarta Pusat", new double[]{AppConfig.DEFAULT_LATITUDE, AppConfig.DEFAULT_LONGITUDE});
        presets.put("Jakarta Selatan", new double[]{-6.2615, 106.8106});
        presets.put("Jakarta Barat", new double[]{-6.1674, 106.7637});
        presets.put("Jakarta Timur", new double[]{-6.2250, 106.9004});
        presets.put("Jakarta Utara", new double[]{-6.1384, 106.8639});
        presets.put("Bandung", new double[]{-6.9175, 107.6191});
        presets.put("Surabaya", new double[]{-7.2575, 112.7521});
        presets.put("Yogyakarta", new double[]{-7.7956, 110.3695});
        presets.put("Semarang", new double[]{-6.9667, 110.4167});
        presets.put("Bogor", new double[]{-6.5971, 106.8060});
        presets.put("Depok", new double[]{-6.4025, 106.7942});
        presets.put("Tangerang", new double[]{-6.1783, 106.6319});
        presets.put("Bekasi", new double[]{-6.2383, 106.9756});
        presets.put("Medan", new double[]{3.5952, 98.6722});
        presets.put("Palembang", new double[]{-2.9761, 104.7754});
        presets.put("Makassar", new double[]{-5.1477, 119.4327});
        return presets;
    }

    public synchronized double getUserLatitude() {
        return userLatitude;
    }

    public synchronized double getUserLongitude() {
        return userLongitude;
    }

    public synchronized String getSelectedCity() {
        return selectedCity;
    }

    public synchronized void setUserLocation(double latitude, double longitude) {
        this.userLatitude = latitude;
        this.userLongitude = longitude;
    }

    public synchronized void selectCityPreset(String city) {
        if (city != null && CITY_PRESETS.containsKey(city)) {
            this.selectedCity = city;
            double[] coords = CITY_PRESETS.get(city);
            this.userLatitude = coords[0];
            this.userLongitude = coords[1];
        }
    }

    public CompletableFuture<MapSnapshot> loadMapSnapshotAsync(String searchQuery) {
        return loadMapSnapshotAsync(searchQuery, false);
    }

    public CompletableFuture<MapSnapshot> loadMapSnapshotAsync(String searchQuery, boolean includePending) {
        double originLat = getUserLatitude();
        double originLng = getUserLongitude();

        return AsyncUiRunner.supplyAsync(() -> {
            List<Facility> facilities = facilityRepository.findAll(includePending).stream()
                    .filter(f -> f.getPublicationStatus() != PublicationStatus.ARCHIVED)
                    .filter(f -> !Double.isNaN(f.getLatitude()) && !Double.isNaN(f.getLongitude()))
                    .filter(f -> !(Math.abs(f.getLatitude()) < 1e-6 && Math.abs(f.getLongitude()) < 1e-6))
                    .toList();
            if (searchQuery != null && !searchQuery.isBlank()) {
                String q = searchQuery.trim().toLowerCase(java.util.Locale.ROOT);
                facilities = facilities.stream()
                        .filter(f -> (f.getFacilityName() != null && f.getFacilityName().toLowerCase(java.util.Locale.ROOT).contains(q))
                                || (f.getAddress() != null && f.getAddress().toLowerCase(java.util.Locale.ROOT).contains(q))
                                || (f.getCity() != null && f.getCity().toLowerCase(java.util.Locale.ROOT).contains(q))
                                || (f.getCategoryName() != null && f.getCategoryName().toLowerCase(java.util.Locale.ROOT).contains(q)))
                        .toList();
            }

            List<Facility> sorted = facilities.stream()
                    .sorted(Comparator.comparingDouble(f -> DistanceCalculator.distanceMeters(
                            originLat, originLng, f.getLatitude(), f.getLongitude())))
                    .toList();

            List<PresencePoint> presences = presenceRepository.findPublicPresencePoints();
            Facility nearest = sorted.isEmpty() ? null : sorted.get(0);
            double nearestDist = nearest != null
                    ? DistanceCalculator.distanceMeters(originLat, originLng, nearest.getLatitude(), nearest.getLongitude())
                    : 0.0;
            return new MapSnapshot(sorted, presences, nearest, nearestDist, facilityRepository.isUsingOfflineFallback());
        });
    }

    public CompletableFuture<OsmApiClient.RouteResult> computeRouteAsync(double targetLat, double targetLng) {
        double originLat = getUserLatitude();
        double originLng = getUserLongitude();
        return AsyncUiRunner.supplyAsync(() ->
                osmApiClient.fetchWalkingRoute(originLat, originLng, targetLat, targetLng));
    }

    public CompletableFuture<Optional<OsmApiClient.GeocodeResult>> geocodeAsync(String query) {
        return AsyncUiRunner.supplyAsync(() -> osmApiClient.searchLocation(query));
    }
}
