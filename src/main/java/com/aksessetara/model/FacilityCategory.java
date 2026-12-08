package com.aksessetara.model;

/**
 * Public facility category (e.g., Transportasi, Rumah Sakit, Ruang Publik, Pendidikan).
 */
public class FacilityCategory {

    private long categoryId;
    private String categoryName;
    private String description;

    public FacilityCategory() {
    }

    public FacilityCategory(long categoryId, String categoryName, String description) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.description = description;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return categoryName != null ? categoryName : "";
    }
}
