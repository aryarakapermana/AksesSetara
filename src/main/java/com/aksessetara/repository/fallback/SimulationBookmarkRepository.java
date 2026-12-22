package com.aksessetara.repository.fallback;

import com.aksessetara.model.FacilityBookmark;
import com.aksessetara.repository.interfaces.BookmarkRepository;

import java.util.List;

/**
 * Thread-safe in-memory implementation of BookmarkRepository backed by SimulationDataStore.
 */
public class SimulationBookmarkRepository implements BookmarkRepository {

    private final SimulationDataStore store;

    public SimulationBookmarkRepository(SimulationDataStore store) {
        this.store = store;
    }

    @Override
    public List<FacilityBookmark> findByUserId(String userId) {
        return store.getBookmarksForUser(userId);
    }

    @Override
    public FacilityBookmark saveBookmark(String userId, long facilityId, String personalNote) {
        return store.saveBookmark(userId, facilityId, personalNote);
    }

    @Override
    public void deleteBookmark(String userId, long facilityId) {
        store.deleteBookmark(userId, facilityId);
    }
}
