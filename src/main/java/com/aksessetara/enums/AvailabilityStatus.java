package com.aksessetara.enums;

public enum AvailabilityStatus {
    AVAILABLE("✓  Tersedia", "Tersedia"),
    UNAVAILABLE("×  Tidak Tersedia", "Tidak Tersedia"),
    UNKNOWN("?  Belum ada data", "Belum ada data");

    private final String badgeText;
    private final String displayLabel;

    AvailabilityStatus(String badgeText, String displayLabel) {
        this.badgeText = badgeText;
        this.displayLabel = displayLabel;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    @Override
    public String toString() {
        return displayLabel;
    }

    public static AvailabilityStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return UNKNOWN;
        }
        String normalized = value.trim();
        if ("NONE".equalsIgnoreCase(normalized)) {
            return UNKNOWN;
        }
        for (AvailabilityStatus status : values()) {
            if (status.name().equalsIgnoreCase(normalized)) {
                return status;
            }
        }
        return UNKNOWN;
    }
}
