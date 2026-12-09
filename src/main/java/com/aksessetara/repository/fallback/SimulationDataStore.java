package com.aksessetara.repository.fallback;

import com.aksessetara.enums.AccessibilityPreference;
import com.aksessetara.enums.AssistanceStatus;
import com.aksessetara.enums.AvailabilityStatus;
import com.aksessetara.enums.PublicationStatus;
import com.aksessetara.enums.ReportStatus;
import com.aksessetara.model.AccessibilityFeature;
import com.aksessetara.model.Facility;
import com.aksessetara.model.FacilityAccessibility;
import com.aksessetara.model.FacilityCategory;
import com.aksessetara.model.PresencePoint;
import com.aksessetara.model.Report;
import com.aksessetara.model.ReportStatusHistory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Shared thread-safe in-memory dataset matching the Figma GUI AksesSetara prototype
 * for offline demos and unconfigured local runs.
 */
public final class SimulationDataStore {

    private final List<FacilityCategory> categories = new CopyOnWriteArrayList<>();
    private final List<AccessibilityFeature> features = new CopyOnWriteArrayList<>();
    private final List<Facility> facilities = new CopyOnWriteArrayList<>();
    private final Map<String, PresencePoint> presencePoints = new ConcurrentHashMap<>();
    private final List<Report> reports = new CopyOnWriteArrayList<>();
    private final List<ReportStatusHistory> reportHistories = new CopyOnWriteArrayList<>();

    private final AtomicLong categorySeq = new AtomicLong(10);
    private final AtomicLong featureSeq = new AtomicLong(10);
    private final AtomicLong facilitySeq = new AtomicLong(10);
    private final AtomicLong reportSeq = new AtomicLong(10);
    private final AtomicLong historySeq = new AtomicLong(10);

    public SimulationDataStore() {
        seedCategories();
        seedFeatures();
        seedFacilities();
        seedPresencePoints();
        seedAdminReports();
    }

    private void seedCategories() {
        categories.add(new FacilityCategory(1, "Transportasi", "Stasiun, halte, dan terminal umum"));
        categories.add(new FacilityCategory(2, "Rumah Sakit", "Fasilitas layanan kesehatan dan klinik"));
        categories.add(new FacilityCategory(3, "Ruang Publik", "Taman kota, ruang terbuka, dan balai warga"));
        categories.add(new FacilityCategory(4, "Pendidikan", "Perpustakaan, sekolah, dan kampus"));
    }

    private void seedFeatures() {
        features.add(new AccessibilityFeature(1, "RAMP", "Ramp", "Jalur landai untuk kursi roda"));
        features.add(new AccessibilityFeature(2, "LIFT", "Lift", "Elevator dengan tombol aksesibel"));
        features.add(new AccessibilityFeature(3, "ACCESSIBLE_TOILET", "Toilet Aksesibel", "Toilet luas dengan pegangan tangan"));
        features.add(new AccessibilityFeature(4, "GUIDING_BLOCK", "Guiding Block", "Ubin pemandu tunanetra"));
        features.add(new AccessibilityFeature(5, "BRAILLE", "Informasi Braille", "Papan petunjuk huruf Braille"));
        features.add(new AccessibilityFeature(6, "AUDIO_LOOP", "Loop pendengaran", "Sistem audio bantu dengar"));
        features.add(new AccessibilityFeature(7, "BISINDO", "Layar Bahasa Isyarat BISINDO", "Kios atau layar layanan bahasa isyarat BISINDO"));
        features.add(new AccessibilityFeature(8, "RUANG_SELA", "Ruang Sela / Ruang Tenang", "Ruang tenang inklusif untuk disabilitas sensorik"));
    }

    private void seedFacilities() {
        facilities.add(createFacility(
                1, 1, "Transportasi", "Stasiun MRT Bundaran HI",
                "Jl. M.H. Thamrin, Menteng, Jakarta Pusat 10310", "Jakarta Pusat",
                "Stasiun transit bawah tanah dengan akses lift dan jalur pemandu.",
                "+62 21 0000 0001", -6.1918, 106.8231, PublicationStatus.PUBLISHED,
                List.of(
                        item(1, 1, "RAMP", "Ramp", AvailabilityStatus.AVAILABLE, "Pintu masuk utara"),
                        item(1, 2, "LIFT", "Lift", AvailabilityStatus.AVAILABLE, "Akses ke peron"),
                        item(1, 3, "ACCESSIBLE_TOILET", "Toilet Aksesibel", AvailabilityStatus.AVAILABLE, "Area concourse"),
                        item(1, 4, "GUIDING_BLOCK", "Guiding Block", AvailabilityStatus.AVAILABLE, "Jalur utama"),
                        item(1, 5, "BRAILLE", "Informasi Braille", AvailabilityStatus.UNKNOWN, "Belum diverifikasi"),
                        item(1, 6, "AUDIO_LOOP", "Loop pendengaran", AvailabilityStatus.UNAVAILABLE, "Belum tersedia")
                )
        ));

        facilities.add(createFacility(
                2, 4, "Pendidikan", "Perpustakaan Jakarta",
                "Jl. Cikini Raya No. 73, Menteng, Jakarta Pusat 10330", "Jakarta Pusat",
                "Perpustakaan umum pusat kota dengan ruang baca inklusif.",
                "+62 21 0000 0002", -6.1899, 106.8390, PublicationStatus.PUBLISHED,
                List.of(
                        item(2, 1, "RAMP", "Ramp", AvailabilityStatus.AVAILABLE, "Lobi utama"),
                        item(2, 2, "LIFT", "Lift", AvailabilityStatus.UNAVAILABLE, "Sedang perbaikan"),
                        item(2, 3, "ACCESSIBLE_TOILET", "Toilet Aksesibel", AvailabilityStatus.AVAILABLE, "Lantai 1"),
                        item(2, 4, "GUIDING_BLOCK", "Guiding Block", AvailabilityStatus.AVAILABLE, "Halaman depan"),
                        item(2, 5, "BRAILLE", "Informasi Braille", AvailabilityStatus.AVAILABLE, "Koleksi khusus"),
                        item(2, 6, "AUDIO_LOOP", "Loop pendengaran", AvailabilityStatus.UNKNOWN, "Belum diverifikasi")
                )
        ));

        facilities.add(createFacility(
                3, 2, "Rumah Sakit", "RS Budi Kemuliaan",
                "Jl. Budi Kemuliaan No. 25, Gambir, Jakarta Pusat 10110", "Jakarta Pusat",
                "Rumah sakit umum dengan akses UGD dan poli ramah kursi roda.",
                "+62 21 0000 0003", -6.1806, 106.8208, PublicationStatus.PENDING,
                List.of(
                        item(3, 1, "RAMP", "Ramp", AvailabilityStatus.AVAILABLE, "Area IGD"),
                        item(3, 2, "LIFT", "Lift", AvailabilityStatus.UNKNOWN, "Sedang didata"),
                        item(3, 3, "ACCESSIBLE_TOILET", "Toilet Aksesibel", AvailabilityStatus.UNKNOWN, "Sedang didata"),
                        item(3, 4, "GUIDING_BLOCK", "Guiding Block", AvailabilityStatus.AVAILABLE, "Selasar utama"),
                        item(3, 5, "BRAILLE", "Informasi Braille", AvailabilityStatus.UNKNOWN, "Belum diverifikasi"),
                        item(3, 6, "AUDIO_LOOP", "Loop pendengaran", AvailabilityStatus.UNAVAILABLE, "Tidak tersedia")
                )
        ));

        facilities.add(createFacility(
                4, 3, "Ruang Publik", "Taman Menteng",
                "Jl. HOS. Cokroaminoto, Menteng, Jakarta Pusat 10310", "Jakarta Pusat",
                "Taman kota terbuka dengan jalur pedestrian rata.",
                "+62 21 0000 0004", -6.1965, 106.8295, PublicationStatus.PUBLISHED,
                List.of(
                        item(4, 1, "RAMP", "Ramp", AvailabilityStatus.AVAILABLE, "Semua pintu taman"),
                        item(4, 2, "LIFT", "Lift", AvailabilityStatus.AVAILABLE, "Area parkir gedung"),
                        item(4, 3, "ACCESSIBLE_TOILET", "Toilet Aksesibel", AvailabilityStatus.AVAILABLE, "Dekat pendopo"),
                        item(4, 4, "GUIDING_BLOCK", "Guiding Block", AvailabilityStatus.AVAILABLE, "Jalur lingkar"),
                        item(4, 5, "BRAILLE", "Informasi Braille", AvailabilityStatus.UNKNOWN, "Belum diverifikasi"),
                        item(4, 6, "AUDIO_LOOP", "Loop pendengaran", AvailabilityStatus.UNAVAILABLE, "Area terbuka")
                )
        ));

        facilities.add(createFacility(
                5, 1, "Transportasi", "Stasiun Gambir",
                "Jl. Medan Merdeka Timur No. 1, Gambir, Jakarta Pusat 10110", "Jakarta Pusat",
                "Stasiun kereta api jarak jauh dengan layanan kursi roda stasiun.",
                "+62 21 0000 0005", -6.1766, 106.8305, PublicationStatus.PUBLISHED,
                List.of(
                        item(5, 1, "RAMP", "Ramp", AvailabilityStatus.AVAILABLE, "Hall selatan"),
                        item(5, 2, "LIFT", "Lift", AvailabilityStatus.UNAVAILABLE, "Akses peron via eskalator/petugas"),
                        item(5, 3, "ACCESSIBLE_TOILET", "Toilet Aksesibel", AvailabilityStatus.AVAILABLE, "Hall keberangkatan"),
                        item(5, 4, "GUIDING_BLOCK", "Guiding Block", AvailabilityStatus.AVAILABLE, "Pintu masuk utama"),
                        item(5, 5, "BRAILLE", "Informasi Braille", AvailabilityStatus.UNKNOWN, "Belum diverifikasi"),
                        item(5, 6, "AUDIO_LOOP", "Loop pendengaran", AvailabilityStatus.UNKNOWN, "Belum diverifikasi")
                )
        ));

        facilities.add(createFacility(
                6, 3, "Ruang Publik", "Taman Lapangan Banteng",
                "Ps. Baru, Sawah Besar, Jakarta Pusat 10710", "Jakarta Pusat",
                "Ruang publik bersejarah dengan jalur pejalan kaki lebar.",
                "+62 21 0000 0006", -6.1702, 106.8350, PublicationStatus.PUBLISHED,
                List.of(
                        item(6, 1, "RAMP", "Ramp", AvailabilityStatus.AVAILABLE, "Gerbang barat"),
                        item(6, 2, "LIFT", "Lift", AvailabilityStatus.UNKNOWN, "Belum diverifikasi"),
                        item(6, 3, "ACCESSIBLE_TOILET", "Toilet Aksesibel", AvailabilityStatus.UNKNOWN, "Belum diverifikasi"),
                        item(6, 4, "GUIDING_BLOCK", "Guiding Block", AvailabilityStatus.AVAILABLE, "Sisi luar taman"),
                        item(6, 5, "BRAILLE", "Informasi Braille", AvailabilityStatus.UNKNOWN, "Belum diverifikasi"),
                        item(6, 6, "AUDIO_LOOP", "Loop pendengaran", AvailabilityStatus.UNAVAILABLE, "Tidak tersedia")
                )
        ));
    }

    private void seedPresencePoints() {
        presencePoints.put("prs-001", new PresencePoint(
                "prs-001", AccessibilityPreference.WHEELCHAIR,
                -6.1932, 106.8214, AssistanceStatus.NEEDS_ASSISTANCE, "Diperbarui sekarang"));
        presencePoints.put("prs-002", new PresencePoint(
                "prs-002", AccessibilityPreference.LOW_VISION,
                -6.1885, 106.8260, AssistanceStatus.NONE, "3 menit lalu"));
        presencePoints.put("prs-003", new PresencePoint(
                "prs-003", AccessibilityPreference.HEARING,
                -6.1972, 106.8255, AssistanceStatus.NEEDS_ASSISTANCE, "5 menit lalu"));
    }

    private void seedAdminReports() {
        Report r1 = new Report();
        r1.setReportId(1);
        r1.setUserId("usr-admin-001");
        r1.setFacilityId(3);
        r1.setFacilityName("RS Budi Kemuliaan");
        r1.setReportType("VERIFIKASI_FASILITAS");
        r1.setDescription("Audit kelengkapan lift dan toilet aksesibel sebelum status dipublikasikan.");
        r1.setStatus(ReportStatus.IN_REVIEW);
        r1.setAdminNote("Menunggu konfirmasi pengelola gedung lantai 2.");
        r1.setReviewedBy("usr-admin-001");
        r1.setCreatedAt(Instant.now().toString());
        r1.setUpdatedAt(Instant.now().toString());
        reports.add(r1);

        Report r2 = new Report();
        r2.setReportId(2);
        r2.setUserId("usr-admin-001");
        r2.setFacilityId(2);
        r2.setFacilityName("Perpustakaan Jakarta");
        r2.setReportType("AUDIT_LAPANGAN");
        r2.setDescription("Pemeriksaan ulang status lift yang dilaporkan sedang dalam perbaikan.");
        r2.setStatus(ReportStatus.SUBMITTED);
        r2.setAdminNote("Dijadwalkan kunjungan lapangan minggu ini.");
        r2.setCreatedAt(Instant.now().toString());
        r2.setUpdatedAt(Instant.now().toString());
        reports.add(r2);

        ReportStatusHistory h1 = new ReportStatusHistory();
        h1.setHistoryId(1);
        h1.setReportId(1);
        h1.setChangedBy("usr-admin-001");
        h1.setOldStatus(ReportStatus.SUBMITTED);
        h1.setNewStatus(ReportStatus.IN_REVIEW);
        h1.setNote("Mulai verifikasi lapangan oleh Admin.");
        h1.setChangedAt(Instant.now().toString());
        reportHistories.add(h1);
    }

    private static Facility createFacility(long id, long catId, String catName, String name, String address,
                                           String city, String desc, String phone, double lat, double lng,
                                           PublicationStatus status, List<FacilityAccessibility> items) {
        Facility f = new Facility();
        f.setFacilityId(id);
        f.setCategoryId(catId);
        f.setCategoryName(catName);
        f.setFacilityName(name);
        f.setAddress(address);
        f.setCity(city);
        f.setDescription(desc);
        f.setPhone(phone);
        f.setLatitude(lat);
        f.setLongitude(lng);
        f.setPublicationStatus(status);
        f.setAccessibilityItems(items);
        f.setCreatedAt(Instant.now().toString());
        f.setUpdatedAt(Instant.now().toString());
        return f;
    }

    private static FacilityAccessibility item(long facilityId, long featureId, String code, String name,
                                              AvailabilityStatus status, String notes) {
        return new FacilityAccessibility(facilityId, featureId, code, name, status, notes);
    }

    public List<FacilityCategory> getCategories() {
        return new ArrayList<>(categories);
    }

    public FacilityCategory saveCategory(FacilityCategory category) {
        if (category.getCategoryId() <= 0) {
            category.setCategoryId(categorySeq.incrementAndGet());
            categories.add(category);
            return category;
        }
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).getCategoryId() == category.getCategoryId()) {
                categories.set(i, category);
                return category;
            }
        }
        categories.add(category);
        return category;
    }

    public void deleteCategory(long categoryId) {
        categories.removeIf(c -> c.getCategoryId() == categoryId);
    }

    public List<AccessibilityFeature> getFeatures() {
        return new ArrayList<>(features);
    }

    public AccessibilityFeature saveFeature(AccessibilityFeature feature) {
        if (feature.getFeatureId() <= 0) {
            feature.setFeatureId(featureSeq.incrementAndGet());
            features.add(feature);
            return feature;
        }
        for (int i = 0; i < features.size(); i++) {
            if (features.get(i).getFeatureId() == feature.getFeatureId()) {
                features.set(i, feature);
                return feature;
            }
        }
        features.add(feature);
        return feature;
    }

    public void deleteFeature(long featureId) {
        features.removeIf(f -> f.getFeatureId() == featureId);
    }

    public List<Facility> getFacilities() {
        return new ArrayList<>(facilities);
    }

    public Facility saveFacility(Facility facility) {
        if (facility.getFacilityId() <= 0) {
            facility.setFacilityId(facilitySeq.incrementAndGet());
            facility.setCreatedAt(Instant.now().toString());
            facility.setUpdatedAt(Instant.now().toString());
            facilities.add(facility);
            return facility;
        }
        facility.setUpdatedAt(Instant.now().toString());
        for (int i = 0; i < facilities.size(); i++) {
            if (facilities.get(i).getFacilityId() == facility.getFacilityId()) {
                facilities.set(i, facility);
                return facility;
            }
        }
        facilities.add(facility);
        return facility;
    }

    public void deleteFacility(long facilityId) {
        facilities.removeIf(f -> f.getFacilityId() == facilityId);
    }

    public List<PresencePoint> getPresencePoints() {
        return new ArrayList<>(presencePoints.values());
    }

    public void upsertUserPresence(String userId, AccessibilityPreference preference, boolean sharePresence,
                                   Double latitude, Double longitude, AssistanceStatus assistanceStatus) {
        String hash = "usr-" + Integer.toUnsignedString((userId != null ? userId : "local").hashCode());
        if (!sharePresence || latitude == null || longitude == null) {
            presencePoints.remove(hash);
            return;
        }
        presencePoints.put(hash, new PresencePoint(
                hash, preference, latitude, longitude, assistanceStatus, "Diperbarui sekarang"));
    }

    public List<Report> getReports() {
        return new ArrayList<>(reports);
    }

    public Report saveReport(Report report) {
        if (report.getReportId() <= 0) {
            report.setReportId(reportSeq.incrementAndGet());
            report.setCreatedAt(Instant.now().toString());
            report.setUpdatedAt(Instant.now().toString());
            reports.add(0, report);
            return report;
        }
        report.setUpdatedAt(Instant.now().toString());
        for (int i = 0; i < reports.size(); i++) {
            if (reports.get(i).getReportId() == report.getReportId()) {
                reports.set(i, report);
                return report;
            }
        }
        reports.add(0, report);
        return report;
    }

    public List<ReportStatusHistory> getHistoriesForReport(long reportId) {
        return reportHistories.stream().filter(h -> h.getReportId() == reportId).toList();
    }

    public void addHistory(ReportStatusHistory history) {
        history.setHistoryId(historySeq.incrementAndGet());
        history.setChangedAt(Instant.now().toString());
        reportHistories.add(0, history);
    }
}
