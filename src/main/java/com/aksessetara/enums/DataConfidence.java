package com.aksessetara.enums;

public enum DataConfidence {
    VERIFIED("✓  Terverifikasi", "Terverifikasi"),
    PARTIAL("◐  Data Sebagian", "Data Sebagian"),
    NO_DATA("?  Belum Ada Data", "Belum Ada Data");

    private final String badgeText;
    private final String displayLabel;

    DataConfidence(String badgeText, String displayLabel) {
        this.badgeText = badgeText;
        this.displayLabel = displayLabel;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public static DataConfidence fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (DataConfidence confidence : values()) {
            if (confidence.name().equalsIgnoreCase(value.trim())) {
                return confidence;
            }
        }
        return null;
    }
}
