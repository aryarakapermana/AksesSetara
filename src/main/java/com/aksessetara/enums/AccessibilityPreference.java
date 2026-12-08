package com.aksessetara.enums;

public enum AccessibilityPreference {
    WHEELCHAIR("Pengguna kursi roda"),
    LOW_VISION("Low vision / penglihatan rendah"),
    HEARING("Tuli / sulit mendengar"),
    COMPANION("Pendamping / keluarga");

    private final String label;

    AccessibilityPreference(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static AccessibilityPreference fromString(String value) {
        if (value == null || value.isBlank()) {
            return WHEELCHAIR;
        }
        String normalized = value.trim();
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
