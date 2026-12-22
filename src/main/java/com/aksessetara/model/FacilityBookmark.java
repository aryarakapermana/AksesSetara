package com.aksessetara.model;

/**
 * Domain entity representing a Member's saved favorite public facility with an optional personal note.
 */
public class FacilityBookmark {

    public static final int MAX_NOTE_LENGTH = 240;

    private long bookmarkId;
    private String userId;
    private long facilityId;
    private String personalNote = "";
    private String createdAt;
    private String updatedAt;
    private Facility facility;

    public FacilityBookmark() {
    }

    public FacilityBookmark(long bookmarkId, String userId, long facilityId,
                            String personalNote, String createdAt, String updatedAt) {
        this.bookmarkId = bookmarkId;
        this.userId = userId;
        this.facilityId = facilityId;
        setPersonalNote(personalNote);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getBookmarkId() {
        return bookmarkId;
    }

    public void setBookmarkId(long bookmarkId) {
        this.bookmarkId = bookmarkId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public long getFacilityId() {
        return facilityId;
    }

    public void setFacilityId(long facilityId) {
        this.facilityId = facilityId;
    }

    public String getPersonalNote() {
        return personalNote;
    }

    public void setPersonalNote(String personalNote) {
        if (personalNote == null) {
            this.personalNote = "";
            return;
        }
        String trimmed = personalNote.trim();
        this.personalNote = trimmed.length() > MAX_NOTE_LENGTH
                ? trimmed.substring(0, MAX_NOTE_LENGTH)
                : trimmed;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Facility getFacility() {
        return facility;
    }

    public void setFacility(Facility facility) {
        this.facility = facility;
    }
}
