package com.aksessetara.model;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;

/**
 * Anonymized disability presence marker returned by get_public_presence_points RPC.
 */
public class PresencePoint {

    private String presenceIdHash;
    private AccessibilityPreference accessibilityPreference = AccessibilityPreference.WHEELCHAIR;
    private double latitude;
    private double longitude;
    private AssistanceStatus assistanceStatus = AssistanceStatus.NEEDS_ASSISTANCE;
    private String updatedAt;

    public PresencePoint() {
    }

    public PresencePoint(String presenceIdHash, AccessibilityPreference accessibilityPreference,
                         double latitude, double longitude, AssistanceStatus assistanceStatus, String updatedAt) {
        this.presenceIdHash = presenceIdHash;
        this.accessibilityPreference = accessibilityPreference != null
                ? accessibilityPreference
                : AccessibilityPreference.WHEELCHAIR;
        this.latitude = latitude;
        this.longitude = longitude;
        this.assistanceStatus = assistanceStatus != null ? assistanceStatus : AssistanceStatus.NONE;
        this.updatedAt = updatedAt;
    }

    public String getPresenceIdHash() {
        return presenceIdHash;
    }

    public void setPresenceIdHash(String presenceIdHash) {
        this.presenceIdHash = presenceIdHash;
    }

    public AccessibilityPreference getAccessibilityPreference() {
        return accessibilityPreference;
    }

    public void setAccessibilityPreference(AccessibilityPreference accessibilityPreference) {
        this.accessibilityPreference = accessibilityPreference != null
                ? accessibilityPreference
                : AccessibilityPreference.WHEELCHAIR;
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

    public AssistanceStatus getAssistanceStatus() {
        return assistanceStatus;
    }

    public void setAssistanceStatus(AssistanceStatus assistanceStatus) {
        this.assistanceStatus = assistanceStatus != null ? assistanceStatus : AssistanceStatus.NONE;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
