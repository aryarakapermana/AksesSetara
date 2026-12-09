package com.aksessetara.enums;

public enum ReportStatus {
    SUBMITTED("Diajukan"),
    IN_REVIEW("Sedang Ditinjau"),
    RESOLVED("Selesai"),
    REJECTED("Ditolak");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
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
