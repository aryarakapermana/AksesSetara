package com.aksessetara.repository.interfaces;

import com.aksessetara.model.FacilityBookmark;

import java.util.List;

/**
 * Abstraction for persisting a Member's saved favorite facilities (Supabase or offline simulation).
 */
public interface BookmarkRepository {

    List<FacilityBookmark> findByUserId(String userId);

    FacilityBookmark saveBookmark(String userId, long facilityId, String personalNote);

    void deleteBookmark(String userId, long facilityId);
}
