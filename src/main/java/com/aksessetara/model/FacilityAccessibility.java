package com.aksessetara.model;

import com.aksessetara.enums.AvailabilityStatus;

/**
 * Junction entity linking a facility to an accessibility feature and its verified status.
 */
public class FacilityAccessibility {

    private long facilityId;
    private long featureId;
    private String featureCode;
    private String featureName;
    private AvailabilityStatus availability = AvailabilityStatus.UNKNOWN;
    private String notes;

    public FacilityAccessibility() {
    }

    public FacilityAccessibility(long facilityId, long featureId, String featureCode, String featureName,
                                 AvailabilityStatus availability, String notes) {
        this.facilityId = facilityId;
        this.featureId = featureId;
        this.featureCode = featureCode;
        this.featureName = featureName;
        this.availability = availability != null ? availability : AvailabilityStatus.UNKNOWN;
        this.notes = notes;
    }

    public long getFacilityId() {
        return facilityId;
    }

    public void setFacilityId(long facilityId) {
        this.facilityId = facilityId;
    }

    public long getFeatureId() {
        return featureId;
    }

    public void setFeatureId(long featureId) {
        this.featureId = featureId;
    }

    public String getFeatureCode() {
        return featureCode;
    }

    public void setFeatureCode(String featureCode) {
        this.featureCode = featureCode;
    }

    public String getFeatureName() {
        return featureName;
    }

    public void setFeatureName(String featureName) {
        this.featureName = featureName;
    }

    public AvailabilityStatus getAvailability() {
        return availability;
    }

    public void setAvailability(AvailabilityStatus availability) {
        this.availability = availability != null ? availability : AvailabilityStatus.UNKNOWN;
    }

    public String getNotes() {
        return notes != null ? notes : "";
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
