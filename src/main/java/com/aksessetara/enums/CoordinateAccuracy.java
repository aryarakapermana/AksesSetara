package com.aksessetara.enums;

public enum CoordinateAccuracy {
    EXACT("⌖  Koordinat lokasi terpetakan", "Terpetakan"),
    APPROX_CITY("≈  Koordinat perkiraan kota", "Perkiraan kota");

    private final String badgeText;
    private final String displayLabel;

    CoordinateAccuracy(String badgeText, String displayLabel) {
        this.badgeText = badgeText;
        this.displayLabel = displayLabel;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public static CoordinateAccuracy fromString(String value) {
        if (value == null || value.isBlank()) {
            return EXACT;
        }
        for (CoordinateAccuracy accuracy : values()) {
            if (accuracy.name().equalsIgnoreCase(value.trim())) {
                return accuracy;
            }
        }
        return EXACT;
    }
}
