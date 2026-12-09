package com.aksessetara.enums;

public enum PublicationStatus {
    PENDING("Draf"),
    PUBLISHED("Dipublikasikan"),
    ARCHIVED("Diarsipkan");

    private final String displayLabel;

    PublicationStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public static PublicationStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return PENDING;
        }
        for (PublicationStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        return PENDING;
    }
}
