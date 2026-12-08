package com.aksessetara.model;

import com.aksessetara.enums.PublicationStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
