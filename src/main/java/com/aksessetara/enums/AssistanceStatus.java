package com.aksessetara.enums;

public enum AssistanceStatus {
    NONE("Aktif berbagi lokasi"),
    NEEDS_ASSISTANCE("Membutuhkan pendamping"),
    ASSISTED("Sedang didampingi");

    private final String label;

    AssistanceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static AssistanceStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return NONE;
        }
        for (AssistanceStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        return NONE;
    }
}
