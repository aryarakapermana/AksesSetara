# AksesSetara — Project Phase & Monitoring Roadmap

Dokumen ini merangkum **7 Fase Pengerjaan** aplikasi **AksesSetara (Desktop JavaFX 21, OpenStreetMap/Leaflet API, & Supabase)** yang telah diselaraskan dengan desain Figma **GUI AksesSetara** (`1280 × 800`), fitur **Sekali Login**, **Peta Interaktif & Berbagi Lokasi Aman**, **Fasilitas Favorit Member**, serta **Ruang Admin Kelola Fasilitas**.

---

## Ringkasan Status Proyek

- [x] **Fase 1: Setup Proyek Maven JavaFX 21, Design Tokens (`theme.css`), & Model OOP**
- [x] **Fase 2: Sistem Sekali Login (`01-Register` & `02-Login` Split-Screen + Persistent Session)**
- [x] **Fase 3: Main Shell, Kartu Profil & Avatar, serta Peta Interaktif (`03-Dashboard-Maps` + OSRM)**
- [x] **Fase 4: Katalog 8 Fitur Berikon Vektor, Detail Fasilitas, Fasilitas Favorit, & Preferensi WCAG**
- [x] **Fase 5: Ruang Admin — Kelola Titik Peta Fasilitas, Kategori, & Fitur (`06-Admin-Dashboard`)**
- [x] **Fase 6: Skema SQL 6 Tabel Supabase (`user_bookmarks`), RLS, & Auto-Refresh JWT REST API**
- [x] **Fase 7: Audit Kualitas (Alibaba OCR, Anti-Slop WCAG), Unit Test, & Packaging Standalone JAR**

---

## Rincian Fase & Checkpoint Verifikasi

### FASE 1: Setup Proyek, Design Tokens, & Fondasi Arsitektur OOP
- [x] `pom.xml` dengan Java 21, `javafx-controls`, `javafx-fxml`, `javafx-web`, `gson`, `junit-jupiter`, dan `maven-shade-plugin`.
- [x] Struktur package MVC + Layered (`config`, `enums`, `model`, `api`, `repository`, `service`, `controller`, `navigation`, `util`).
- [x] `theme.css` sesuai palet resmi (`#00105B`, `#6061B6`, `#C9B5E0`, `#FCF9EC`, `#FFFFFF`) lengkap dengan mode Kontras Tinggi dan Skala Teks 100–150%.

### FASE 2: Sistem Sekali Login & Autentikasi (`01-Register` & `02-Login`)
- [x] `SessionManager` berbasis `java.util.prefs.Preferences` untuk menyimpan sesi lokal (*Sekali Login*).
- [x] Desain *split-screen* sesuai Figma (panel ilustrasi lavender kiri + formulir putih kanan + animasi masuk halus menghormati *Reduce Motion*).
- [x] Registrasi langsung auto-login ke Dashboard; tautan demo Admin disembunyikan otomatis saat mode Cloud aktif.

### FASE 3: Main Shell, Profil Header & Peta Interaktif (`03-Dashboard-Maps`)
- [x] `main-shell.fxml`: Header `80px` dengan Global Search, badge sesi, dan tombol profil klik-saja (unggah/hapus foto profil bulat via `ProfileAvatarService`).
- [x] `dashboard-maps.fxml` + `leaflet-map.html`: Integrasi OpenStreetMap + Leaflet + OSRM Routing + fallback kanvas skematik offline (`SchematicMapView`).
- [x] Slide-over `Drawer-Facility` (ikon vektor fitur, simpan favorit cepat untuk Member, rute OSRM) dan `Drawer-Presence` (koordinat dikaburkan ±110 m).

### FASE 4: Katalog, Detail, Fasilitas Favorit, & Preferensi WCAG (`04`, `05`, `07`, Favorit)
- [x] `facility-catalog.fxml`: Filter teks, kategori, kota, 8 chip fitur berikon vektor (`FeatureIconFactory`), pencocokan profil disabilitas, dan badge `★ Favorit`.
- [x] `favorite-facilities.fxml`: Halaman khusus Member untuk mencari favorit, mengedit catatan akses pribadi (maks. 240 karakter), buka rute 1-klik, dan hapus favorit.
- [x] `accessibility-preferences.fxml`: Pilihan profil disabilitas, skala teks 100/125/150%, Kontras Tinggi, Kurangi Gerakan, serta opt-in berbagi lokasi (disembunyikan & diblokir untuk Admin).

### FASE 5: Ruang Admin — Kelola Fasilitas (`06-Admin-Dashboard`)
- [x] `admin-facilities.fxml`: Kartu KPI, tabel cari/urut/paginasi, form tambah/ubah titik peta dengan matriks fitur berikon (mempertahankan `notes` & `last_verified_at`), *Coordinate Picker* bertema WCAG, serta dialog konfirmasi hapus.

### FASE 6: Skema SQL 6 Tabel Supabase, RLS, & Koneksi Cloud REST API
- [x] `database/schema.sql`, `database/rls-policies.sql` (6/6 tabel RLS aktif + 1 RPC `get_public_presence_points`), dan `database/seed.sql`.
- [x] Implementasi penuh `Supabase*Repository` dengan auto-refresh JWT saat `401 Unauthorized` + fallback otomatis ke `Simulation*Repository`.

### FASE 7: Audit Kualitas & Packaging Distribusi
- [x] Unit test JUnit 5 penuh mencakup Auth, Admin RBAC, Bookmark CRUD, Peta/Haversine, Model/Enum/Ikon, dan integrasi JSON/HTTP.
- [x] Standar Alibaba Open Code Review + Anti-Slop WCAG + Standalone Fat JAR via `mvn clean package`.
