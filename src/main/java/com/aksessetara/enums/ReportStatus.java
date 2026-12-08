package com.aksessetara.enums;

public enum ReportStatus {
    SUBMITTED("SUBMITTED"),
    IN_REVIEW("IN_REVIEW"),
    RESOLVED("RESOLVED"),
    REJECTED("REJECTED");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static ReportStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return SUBMITTED;
        }
        for (ReportStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        return SUBMITTED;
    }
}
