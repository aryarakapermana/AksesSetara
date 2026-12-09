package com.aksessetara.enums;

public enum AvailabilityStatus {
    AVAILABLE("✓  Tersedia", "Tersedia"),
    UNAVAILABLE("×  Tidak Tersedia", "Tidak Tersedia"),
    UNKNOWN("?  Belum Diverifikasi", "Belum Diverifikasi");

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
        for (AvailabilityStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        return UNKNOWN;
    }
}
