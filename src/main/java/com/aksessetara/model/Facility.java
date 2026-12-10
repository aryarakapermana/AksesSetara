package com.aksessetara.model;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.CoordinateAccuracy;
import com.aksessetara.enums.DataConfidence;
import com.aksessetara.enums.PublicationStatus;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Public facility entity including geolocation coordinates and accessibility checklist items.
 */
public class Facility {

    private long facilityId;
    private long categoryId;
    private String categoryName;
    private String createdBy;
    private String facilityName;
    private String address;
    private String city;
    private String description;
    private String phone;
    private double latitude;
    private double longitude;
    private PublicationStatus publicationStatus = PublicationStatus.PENDING;
    private DataConfidence dataConfidence;
    private CoordinateAccuracy coordinateAccuracy = CoordinateAccuracy.EXACT;
    private String lastVerifiedAt;
    private String createdAt;
    private String updatedAt;
    private final List<FacilityAccessibility> accessibilityItems = new ArrayList<>();

    public Facility() {
    }

    public long getFacilityId() {
        return facilityId;
    }

    public void setFacilityId(long facilityId) {
        this.facilityId = facilityId;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getFacilityName() {
        return facilityName;
    }

    public void setFacilityName(String facilityName) {
        this.facilityName = facilityName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public PublicationStatus getPublicationStatus() {
        return publicationStatus;
    }

    public void setPublicationStatus(PublicationStatus publicationStatus) {
        this.publicationStatus = publicationStatus != null ? publicationStatus : PublicationStatus.PENDING;
    }

    public DataConfidence getDataConfidence() {
        return resolveDataConfidence();
    }

    public void setDataConfidence(DataConfidence dataConfidence) {
        this.dataConfidence = dataConfidence;
    }

    public DataConfidence resolveDataConfidence() {
        if (dataConfidence != null) {
            return dataConfidence;
        }
        int confirmed = getConfirmedFeatureCount();
        if (confirmed >= 3) {
            return DataConfidence.VERIFIED;
        }
        if (confirmed >= 1) {
            return DataConfidence.PARTIAL;
        }
        return DataConfidence.NO_DATA;
    }

    public CoordinateAccuracy getCoordinateAccuracy() {
        return coordinateAccuracy != null ? coordinateAccuracy : CoordinateAccuracy.EXACT;
    }

    public void setCoordinateAccuracy(CoordinateAccuracy coordinateAccuracy) {
        this.coordinateAccuracy = coordinateAccuracy != null ? coordinateAccuracy : CoordinateAccuracy.EXACT;
    }

    public String getLastVerifiedAt() {
        return lastVerifiedAt;
    }

    public void setLastVerifiedAt(String lastVerifiedAt) {
        this.lastVerifiedAt = lastVerifiedAt;
    }

    public String getFormattedLastVerified() {
        if (lastVerifiedAt == null || lastVerifiedAt.isBlank()) {
            return "Belum tercatat tanggal audit";
        }
        try {
            Instant instant = Instant.parse(lastVerifiedAt.trim());
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))
                    .withZone(ZoneId.of("Asia/Jakarta"));
            return "Terakhir diperiksa: " + fmt.format(instant);
        } catch (RuntimeException ignored) {
            String raw = lastVerifiedAt.trim();
            return "Terakhir diperiksa: " + (raw.length() >= 10 ? raw.substring(0, 10) : raw);
        }
    }

    public int getConfirmedFeatureCount() {
        return (int) accessibilityItems.stream()
                .filter(i -> i.getAvailability() == AvailabilityStatus.AVAILABLE
                        || i.getAvailability() == AvailabilityStatus.UNAVAILABLE)
                .count();
    }

    public int getAvailableFeatureCount() {
        return (int) accessibilityItems.stream()
                .filter(i -> i.getAvailability() == AvailabilityStatus.AVAILABLE)
                .count();
    }

    public boolean matchesPreference(AccessibilityPreference preference) {
        if (preference == null || preference == AccessibilityPreference.COMPANION) {
            return true;
        }
        Set<String> codes = preference.getRecommendedFeatureCodes();
        if (codes.isEmpty()) {
            return true;
        }
        return codes.stream().anyMatch(this::hasAvailableFeature);
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<FacilityAccessibility> getAccessibilityItems() {
        return Collections.unmodifiableList(accessibilityItems);
    }

    public void setAccessibilityItems(List<FacilityAccessibility> items) {
        accessibilityItems.clear();
        if (items != null) {
            accessibilityItems.addAll(items);
        }
    }

    public boolean hasAvailableFeature(String featureCode) {
        if (featureCode == null || featureCode.isBlank()) {
            return false;
        }
        return accessibilityItems.stream()
                .anyMatch(item -> featureCode.equalsIgnoreCase(item.getFeatureCode())
                        && item.getAvailability() == com.aksessetara.enums.AvailabilityStatus.AVAILABLE);
    }
}
