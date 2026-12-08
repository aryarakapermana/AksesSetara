package com.aksessetara.enums;

public enum AvailabilityStatus {
    AVAILABLE("✓  AVAILABLE"),
    UNAVAILABLE("×  UNAVAILABLE"),
    UNKNOWN("?  UNKNOWN");

    private final String badgeText;

    AvailabilityStatus(String badgeText) {
        this.badgeText = badgeText;
    }

    public String getBadgeText() {
        return badgeText;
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
