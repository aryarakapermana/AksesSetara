package com.aksessetara;

import com.aksessetara.api.OsmApiClient;
import com.aksessetara.config.AppConfig;
import com.aksessetara.controller.DashboardMapsController;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.model.Facility;
import com.aksessetara.repository.fallback.SimulationDataStore;
import com.aksessetara.repository.fallback.SimulationFacilityRepository;
import com.aksessetara.repository.fallback.SimulationPresenceRepository;
import com.aksessetara.service.FacilityService;
import com.aksessetara.service.MapService;
import com.aksessetara.util.DistanceCalculator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MapAndFacilityServiceTest {

    @Test
    void haversineDistanceMatchesBundaranHiReference() {
        double meters = DistanceCalculator.distanceMeters(
                AppConfig.DEFAULT_LATITUDE, AppConfig.DEFAULT_LONGITUDE, -6.1918, 106.8231);
        assertTrue(meters > 300 && meters < 650, "Expected ~490m, got " + meters);
        assertEquals("450 m", DistanceCalculator.formatDistance(450));
        assertTrue(DistanceCalculator.formatDistance(1250).contains("km"));
    }

    @Test
    void facilityServiceFiltersByCategoryFeatureAndQuery() {
        SimulationDataStore store = new SimulationDataStore();
        FacilityService service = new FacilityService(new SimulationFacilityRepository(store));
        List<Facility> published = service.getPublishedFacilitiesAsync().join();
        assertEquals(5, published.size());

        List<Facility> withLift = service.filterAndSortByDistance(
                published, "", "Transportasi", "Jakarta Pusat", Set.of("LIFT"),
                AppConfig.DEFAULT_LATITUDE, AppConfig.DEFAULT_LONGITUDE);
        assertEquals(1, withLift.size());
        assertEquals("Stasiun MRT Bundaran HI", withLift.get(0).getFacilityName());
    }

    @Test
    void mapServiceLoadsSnapshotAndPresencePoints() {
        SimulationDataStore store = new SimulationDataStore();
        MapService mapService = new MapService(
                new SimulationFacilityRepository(store),
                new SimulationPresenceRepository(store),
                new OsmApiClient());
        MapService.MapSnapshot snapshot = mapService.loadMapSnapshotAsync(null).join();
        assertEquals(5, snapshot.facilities().size());
        assertEquals(3, snapshot.presencePoints().size());
        assertNotNull(snapshot.nearestFacility());
        assertEquals("Stasiun MRT Bundaran HI", snapshot.nearestFacility().getFacilityName());

        MapService.MapSnapshot withPending = mapService.loadMapSnapshotAsync(null, true).join();
        assertEquals(6, withPending.facilities().size());
        assertEquals("Stasiun MRT Bundaran HI", withPending.facilities().get(0).getFacilityName());
    }

    @Test
    void cityPresetsHaveAccurateIndonesianCoordinates() {
        double[] surabaya = MapService.CITY_PRESETS.get("Surabaya");
        assertNotNull(surabaya);
        assertEquals(-7.2575, surabaya[0], 0.01);
        assertEquals(112.7521, surabaya[1], 0.01);
    }

    @Test
    void categorySymbolMappingMatchesFacilityTypes() {
        assertEquals("+", DashboardMapsController.symbolForCategory("Rumah Sakit"));
        assertEquals("▤", DashboardMapsController.symbolForCategory("Pendidikan"));
        assertEquals("🌳", DashboardMapsController.symbolForCategory("Ruang Publik"));
        assertEquals("▣", DashboardMapsController.symbolForCategory("Transportasi"));
        assertEquals("▣", DashboardMapsController.symbolForCategory(null));
    }

    @Test
    void drawerFeatureStatusPopoverDescriptionUsesNotesOrClearFallback() {
        assertEquals(
                "Ketersediaan Informasi Braille belum terverifikasi di lokasi ini.",
                DashboardMapsController.buildFeatureStatusDescription(
                        "Informasi Braille", AvailabilityStatus.UNKNOWN, ""));
        assertEquals(
                "Fasilitas Ramp tersedia dan terverifikasi di lokasi ini.",
                DashboardMapsController.buildFeatureStatusDescription(
                        "Ramp", AvailabilityStatus.AVAILABLE, null));
        assertEquals(
                "Fasilitas Lift tidak tersedia di lokasi ini.",
                DashboardMapsController.buildFeatureStatusDescription(
                        "Lift", AvailabilityStatus.UNAVAILABLE, "  "));
        assertEquals(
                "Ramp landai di pintu utara (kemiringan 5 derajat).",
                DashboardMapsController.buildFeatureStatusDescription(
                        "Ramp", AvailabilityStatus.AVAILABLE,
                        "  Ramp landai di pintu utara (kemiringan 5 derajat).  "));
    }
}
