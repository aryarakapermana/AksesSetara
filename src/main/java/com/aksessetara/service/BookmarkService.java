package com.aksessetara.service;

import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityBookmark;
import com.aksessetara.model.User;
import com.aksessetara.model.UserSession;
import com.aksessetara.repository.interfaces.BookmarkRepository;
import com.aksessetara.repository.interfaces.FacilityRepository;
import com.aksessetara.util.AsyncUiRunner;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Member-only business service managing saved favorite facilities and personal accessibility notes.
 */
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final FacilityRepository facilityRepository;
    private final SessionManager sessionManager;

    public BookmarkService(BookmarkRepository bookmarkRepository,
                           FacilityRepository facilityRepository,
                           SessionManager sessionManager) {
        this.bookmarkRepository = bookmarkRepository;
        this.facilityRepository = facilityRepository;
        this.sessionManager = sessionManager;
    }

    private User requireMember() {
        UserSession session = sessionManager.getCurrentSession()
                .orElseThrow(() -> new SecurityException("Silakan masuk terlebih dahulu."));
        User user = session.getUser();
        if (user == null || user.getUserId() == null || user.getUserId().isBlank()) {
            throw new SecurityException("Sesi pengguna tidak valid.");
        }
        if (user.isAdmin()) {
            throw new SecurityException("Fitur fasilitas favorit hanya tersedia untuk akun pengguna.");
        }
        return user;
    }

    public CompletableFuture<List<FacilityBookmark>> getMyBookmarksAsync() {
        return AsyncUiRunner.supplyAsync(() -> {
            User member = requireMember();
            List<FacilityBookmark> bookmarks = bookmarkRepository.findByUserId(member.getUserId());
            if (bookmarks.isEmpty()) {
                return List.of();
            }

            List<Facility> published = facilityRepository.findAll(false);
            Map<Long, Facility> byId = new HashMap<>();
            for (Facility f : published) {
                byId.put(f.getFacilityId(), f);
            }

            List<FacilityBookmark> hydrated = new ArrayList<>();
            for (FacilityBookmark bm : bookmarks) {
                Facility fac = byId.get(bm.getFacilityId());
                if (fac != null) {
                    bm.setFacility(fac);
                    hydrated.add(bm);
                }
            }
            return hydrated;
        });
    }

    public CompletableFuture<Set<Long>> getMyBookmarkedFacilityIdsAsync() {
        return AsyncUiRunner.supplyAsync(() -> {
            UserSession session = sessionManager.getCurrentSession().orElse(null);
            if (session == null || session.getUser() == null || session.getUser().isAdmin()) {
                return Set.of();
            }
            String userId = session.getUser().getUserId();
            if (userId == null || userId.isBlank()) {
                return Set.of();
            }
            List<FacilityBookmark> bookmarks = bookmarkRepository.findByUserId(userId);
            Set<Long> ids = new HashSet<>();
            for (FacilityBookmark bm : bookmarks) {
                ids.add(bm.getFacilityId());
            }
            return ids;
        });
    }

    public CompletableFuture<Optional<FacilityBookmark>> findMyBookmarkForFacilityAsync(long facilityId) {
        return AsyncUiRunner.supplyAsync(() -> {
            UserSession session = sessionManager.getCurrentSession().orElse(null);
            if (session == null || session.getUser() == null || session.getUser().isAdmin()) {
                return Optional.empty();
            }
            String userId = session.getUser().getUserId();
            if (userId == null || userId.isBlank()) {
                return Optional.empty();
            }
            return bookmarkRepository.findByUserId(userId).stream()
                    .filter(b -> b.getFacilityId() == facilityId)
                    .findFirst();
        });
    }

    public CompletableFuture<FacilityBookmark> saveOrUpdateBookmarkAsync(long facilityId, String personalNote) {
        return AsyncUiRunner.supplyAsync(() -> {
            User member = requireMember();
            if (facilityId <= 0) {
                throw new IllegalArgumentException("Fasilitas tidak valid.");
            }
            String cleanNote = personalNote != null ? personalNote.trim() : "";
            if (cleanNote.length() > FacilityBookmark.MAX_NOTE_LENGTH) {
                throw new IllegalArgumentException(
                        "Catatan pribadi maksimal " + FacilityBookmark.MAX_NOTE_LENGTH + " karakter.");
            }
            return bookmarkRepository.saveBookmark(member.getUserId(), facilityId, cleanNote);
        });
    }

    public CompletableFuture<Void> removeBookmarkAsync(long facilityId) {
        return AsyncUiRunner.supplyAsync(() -> {
            User member = requireMember();
            bookmarkRepository.deleteBookmark(member.getUserId(), facilityId);
            return null;
        });
    }
}
