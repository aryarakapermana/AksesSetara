package com.aksessetara.enums;

import java.util.Set;

public enum AccessibilityPreference {
    WHEELCHAIR("Pengguna kursi roda",
            Set.of("RAMP", "LIFT", "ACCESSIBLE_TOILET"),
            "Jalur Landai, Lift, Toilet Aksesibel"),
    LOW_VISION("Penglihatan rendah",
            Set.of("GUIDING_BLOCK", "BRAILLE"),
            "Ubin Pemandu, Informasi Braille"),
    HEARING("Tuli / sulit mendengar",
            Set.of("BISINDO", "AUDIO_LOOP"),
            "Layar BISINDO, Loop Pendengaran"),
    COMPANION("Pendamping / keluarga",
            Set.of(),
            "Semua fitur aksesibilitas");

    private final String label;
    private final Set<String> recommendedFeatureCodes;
    private final String recommendedFeatureSummary;

    AccessibilityPreference(String label, Set<String> recommendedFeatureCodes, String recommendedFeatureSummary) {
        this.label = label;
        this.recommendedFeatureCodes = recommendedFeatureCodes;
        this.recommendedFeatureSummary = recommendedFeatureSummary;
    }

    public String getLabel() {
        return label;
    }

    public Set<String> getRecommendedFeatureCodes() {
        return recommendedFeatureCodes;
    }

    public String getRecommendedFeatureSummary() {
        return recommendedFeatureSummary;
    }

    public static AccessibilityPreference fromString(String value) {
        if (value == null || value.isBlank()) {
            return WHEELCHAIR;
        }
        String normalized = value.trim();
        if (normalized.toLowerCase(java.util.Locale.ROOT).contains("low vision")) {
            return LOW_VISION;
        }
        for (AccessibilityPreference pref : values()) {
            if (pref.name().equalsIgnoreCase(normalized) || pref.label.equalsIgnoreCase(normalized)) {
                return pref;
            }
        }
        return WHEELCHAIR;
    }

    @Override
    public String toString() {
        return label;
    }
}
