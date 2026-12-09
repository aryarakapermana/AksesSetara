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
('AUDIO_LOOP', 'Loop pendengaran', 'Sistem audio bantu dengar')
ON CONFLICT (feature_code) DO NOTHING;

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Stasiun MRT Bundaran HI', 'Jl. M.H. Thamrin, Menteng, Jakarta Pusat 10310', 'Jakarta Pusat',
       'Stasiun transit bawah tanah dengan akses lift dan jalur pemandu.', '+62 21 0000 0001', -6.1918, 106.8231, 'PUBLISHED'
FROM public.facility_categories c WHERE c.category_name = 'Transportasi';

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Perpustakaan Jakarta', 'Jl. Cikini Raya No. 73, Menteng, Jakarta Pusat 10330', 'Jakarta Pusat',
       'Perpustakaan umum pusat kota dengan ruang baca inklusif.', '+62 21 0000 0002', -6.1899, 106.8390, 'PUBLISHED'
FROM public.facility_categories c WHERE c.category_name = 'Pendidikan';

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'RS Budi Kemuliaan', 'Jl. Budi Kemuliaan No. 25, Gambir, Jakarta Pusat 10110', 'Jakarta Pusat',
       'Rumah sakit umum dengan akses UGD dan poli ramah kursi roda.', '+62 21 0000 0003', -6.1806, 106.8208, 'PENDING'
FROM public.facility_categories c WHERE c.category_name = 'Rumah Sakit';

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Taman Menteng', 'Jl. HOS. Cokroaminoto, Menteng, Jakarta Pusat 10310', 'Jakarta Pusat',
       'Taman kota terbuka dengan jalur pedestrian rata.', '+62 21 0000 0004', -6.1965, 106.8295, 'PUBLISHED'
FROM public.facility_categories c WHERE c.category_name = 'Ruang Publik';

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Stasiun Gambir', 'Jl. Medan Merdeka Timur No. 1, Gambir, Jakarta Pusat 10110', 'Jakarta Pusat',
       'Stasiun kereta api jarak jauh dengan layanan kursi roda stasiun.', '+62 21 0000 0005', -6.1766, 106.8305, 'PUBLISHED'
FROM public.facility_categories c WHERE c.category_name = 'Transportasi';

INSERT INTO public.facilities (category_id, facility_name, address, city, description, phone, latitude, longitude, publication_status)
SELECT c.category_id, 'Taman Lapangan Banteng', 'Ps. Baru, Sawah Besar, Jakarta Pusat 10710', 'Jakarta Pusat',
       'Ruang publik bersejarah dengan jalur pejalan kaki lebar.', '+62 21 0000 0006', -6.1702, 106.8350, 'PUBLISHED'
FROM public.facility_categories c WHERE c.category_name = 'Ruang Publik';
