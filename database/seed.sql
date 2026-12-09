-- AksesSetara Seed Data (Categories, Features, and Jakarta Pusat Sample Facilities)

INSERT INTO public.facility_categories (category_name, description) VALUES
('Transportasi', 'Stasiun, halte, dan terminal umum'),
('Rumah Sakit', 'Fasilitas layanan kesehatan dan klinik'),
('Ruang Publik', 'Taman kota, ruang terbuka, dan balai warga'),
('Pendidikan', 'Perpustakaan, sekolah, dan kampus')
ON CONFLICT (category_name) DO NOTHING;

INSERT INTO public.accessibility_features (feature_code, feature_name, description) VALUES
('RAMP', 'Ramp', 'Jalur landai untuk kursi roda'),
('LIFT', 'Lift', 'Elevator dengan tombol aksesibel'),
('ACCESSIBLE_TOILET', 'Toilet Aksesibel', 'Toilet luas dengan pegangan tangan'),
('GUIDING_BLOCK', 'Guiding Block', 'Ubin pemandu tunanetra'),
('BRAILLE', 'Informasi Braille', 'Papan petunjuk huruf Braille'),
('AUDIO_LOOP', 'Loop pendengaran', 'Sistem audio bantu dengar'),
('BISINDO', 'Layar Bahasa Isyarat BISINDO', 'Kios atau layar informasi layanan bahasa isyarat BISINDO'),
('RUANG_SELA', 'Ruang Sela / Ruang Tenang', 'Ruang tenang inklusif bagi pengguna disabilitas sensorik atau neurodivergen')
ON CONFLICT (feature_code) DO NOTHING;

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Stasiun MRT Bundaran HI', 'Jl. M.H. Thamrin, Menteng, Jakarta Pusat 10310', 'Jakarta Pusat',
       'Stasiun transit bawah tanah dengan akses lift dan jalur pemandu.', '+62 21 0000 0001', -6.1918, 106.8231, 'PUBLISHED'
FROM public.facility_categories c
WHERE c.category_name = 'Transportasi'
  AND NOT EXISTS (SELECT 1 FROM public.facilities f WHERE f.facility_name = 'Stasiun MRT Bundaran HI');

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Perpustakaan Jakarta', 'Jl. Cikini Raya No. 73, Menteng, Jakarta Pusat 10330', 'Jakarta Pusat',
       'Perpustakaan umum pusat kota dengan ruang baca inklusif.', '+62 21 0000 0002', -6.1899, 106.8390, 'PUBLISHED'
FROM public.facility_categories c
WHERE c.category_name = 'Pendidikan'
  AND NOT EXISTS (SELECT 1 FROM public.facilities f WHERE f.facility_name = 'Perpustakaan Jakarta');

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'RS Budi Kemuliaan', 'Jl. Budi Kemuliaan No. 25, Gambir, Jakarta Pusat 10110', 'Jakarta Pusat',
       'Rumah sakit umum dengan akses UGD dan poli ramah kursi roda.', '+62 21 0000 0003', -6.1806, 106.8208, 'PENDING'
FROM public.facility_categories c
WHERE c.category_name = 'Rumah Sakit'
  AND NOT EXISTS (SELECT 1 FROM public.facilities f WHERE f.facility_name = 'RS Budi Kemuliaan');

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Taman Menteng', 'Jl. HOS. Cokroaminoto, Menteng, Jakarta Pusat 10310', 'Jakarta Pusat',
       'Taman kota terbuka dengan jalur pedestrian rata.', '+62 21 0000 0004', -6.1965, 106.8295, 'PUBLISHED'
FROM public.facility_categories c
WHERE c.category_name = 'Ruang Publik'
  AND NOT EXISTS (SELECT 1 FROM public.facilities f WHERE f.facility_name = 'Taman Menteng');

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Stasiun Gambir', 'Jl. Medan Merdeka Timur No. 1, Gambir, Jakarta Pusat 10110', 'Jakarta Pusat',
       'Stasiun kereta api jarak jauh dengan layanan kursi roda stasiun.', '+62 21 0000 0005', -6.1766, 106.8305, 'PUBLISHED'
FROM public.facility_categories c
WHERE c.category_name = 'Transportasi'
  AND NOT EXISTS (SELECT 1 FROM public.facilities f WHERE f.facility_name = 'Stasiun Gambir');

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Taman Lapangan Banteng', 'Ps. Baru, Sawah Besar, Jakarta Pusat 10710', 'Jakarta Pusat',
       'Ruang publik bersejarah dengan jalur pejalan kaki lebar.', '+62 21 0000 0006', -6.1702, 106.8350, 'PUBLISHED'
FROM public.facility_categories c
WHERE c.category_name = 'Ruang Publik'
  AND NOT EXISTS (SELECT 1 FROM public.facilities f WHERE f.facility_name = 'Taman Lapangan Banteng');

-- Accessibility checklist matrix for the 6 seeded Jakarta Pusat facilities
INSERT INTO public.facility_accessibility (facility_id, feature_id, availability, notes)
SELECT f.facility_id, af.feature_id, v.availability, v.notes
FROM (VALUES
    ('Stasiun MRT Bundaran HI', 'RAMP', 'AVAILABLE', 'Pintu masuk utara'),
    ('Stasiun MRT Bundaran HI', 'LIFT', 'AVAILABLE', 'Akses ke peron'),
    ('Stasiun MRT Bundaran HI', 'ACCESSIBLE_TOILET', 'AVAILABLE', 'Area concourse'),
    ('Stasiun MRT Bundaran HI', 'GUIDING_BLOCK', 'AVAILABLE', 'Jalur utama'),
    ('Stasiun MRT Bundaran HI', 'BRAILLE', 'UNKNOWN', 'Belum diverifikasi'),
    ('Stasiun MRT Bundaran HI', 'AUDIO_LOOP', 'UNAVAILABLE', 'Belum tersedia'),

    ('Perpustakaan Jakarta', 'RAMP', 'AVAILABLE', 'Lobi utama'),
    ('Perpustakaan Jakarta', 'LIFT', 'UNAVAILABLE', 'Sedang perbaikan'),
    ('Perpustakaan Jakarta', 'ACCESSIBLE_TOILET', 'AVAILABLE', 'Lantai 1'),
    ('Perpustakaan Jakarta', 'GUIDING_BLOCK', 'AVAILABLE', 'Halaman depan'),
    ('Perpustakaan Jakarta', 'BRAILLE', 'AVAILABLE', 'Koleksi khusus'),
    ('Perpustakaan Jakarta', 'AUDIO_LOOP', 'UNKNOWN', 'Belum diverifikasi'),

    ('RS Budi Kemuliaan', 'RAMP', 'AVAILABLE', 'Area IGD'),
    ('RS Budi Kemuliaan', 'LIFT', 'UNKNOWN', 'Sedang didata'),
    ('RS Budi Kemuliaan', 'ACCESSIBLE_TOILET', 'UNKNOWN', 'Sedang didata'),
    ('RS Budi Kemuliaan', 'GUIDING_BLOCK', 'AVAILABLE', 'Selasar utama'),
    ('RS Budi Kemuliaan', 'BRAILLE', 'UNKNOWN', 'Belum diverifikasi'),
    ('RS Budi Kemuliaan', 'AUDIO_LOOP', 'UNAVAILABLE', 'Tidak tersedia'),

    ('Taman Menteng', 'RAMP', 'AVAILABLE', 'Semua pintu taman'),
    ('Taman Menteng', 'LIFT', 'AVAILABLE', 'Area parkir gedung'),
    ('Taman Menteng', 'ACCESSIBLE_TOILET', 'AVAILABLE', 'Dekat pendopo'),
    ('Taman Menteng', 'GUIDING_BLOCK', 'AVAILABLE', 'Jalur lingkar'),
    ('Taman Menteng', 'BRAILLE', 'UNKNOWN', 'Belum diverifikasi'),
    ('Taman Menteng', 'AUDIO_LOOP', 'UNAVAILABLE', 'Area terbuka'),

    ('Stasiun Gambir', 'RAMP', 'AVAILABLE', 'Hall selatan'),
    ('Stasiun Gambir', 'LIFT', 'UNAVAILABLE', 'Akses peron via eskalator/petugas'),
    ('Stasiun Gambir', 'ACCESSIBLE_TOILET', 'AVAILABLE', 'Hall keberangkatan'),
    ('Stasiun Gambir', 'GUIDING_BLOCK', 'AVAILABLE', 'Pintu masuk utama'),
    ('Stasiun Gambir', 'BRAILLE', 'UNKNOWN', 'Belum diverifikasi'),
    ('Stasiun Gambir', 'AUDIO_LOOP', 'UNKNOWN', 'Belum diverifikasi'),

    ('Taman Lapangan Banteng', 'RAMP', 'AVAILABLE', 'Gerbang barat'),
    ('Taman Lapangan Banteng', 'LIFT', 'UNKNOWN', 'Belum diverifikasi'),
    ('Taman Lapangan Banteng', 'ACCESSIBLE_TOILET', 'UNKNOWN', 'Belum diverifikasi'),
    ('Taman Lapangan Banteng', 'GUIDING_BLOCK', 'AVAILABLE', 'Sisi luar taman'),
    ('Taman Lapangan Banteng', 'BRAILLE', 'UNKNOWN', 'Belum diverifikasi'),
    ('Taman Lapangan Banteng', 'AUDIO_LOOP', 'UNAVAILABLE', 'Tidak tersedia')
) AS v(facility_name, feature_code, availability, notes)
JOIN public.facilities f ON f.facility_name = v.facility_name
JOIN public.accessibility_features af ON af.feature_code = v.feature_code
ON CONFLICT (facility_id, feature_id) DO NOTHING;
