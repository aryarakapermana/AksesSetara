package com.aksessetara.model;

/**
 * Master accessibility feature definition (e.g., RAMP, LIFT, ACCESSIBLE_TOILET).
 */
public class AccessibilityFeature {

    private long featureId;
    private String featureCode;
    private String featureName;
    private String description;

    public AccessibilityFeature() {
    }

    public AccessibilityFeature(long featureId, String featureCode, String featureName, String description) {
        this.featureId = featureId;
        this.featureCode = featureCode;
        this.featureName = featureName;
        this.description = description;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return featureName != null ? featureName : "";
    }
}
