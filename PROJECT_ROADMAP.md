# AksesSetara — Project Phase & Monitoring Roadmap (Updated to Figma GUI)

Dokumen ini membagi pengerjaan proyek **AksesSetara (Desktop JavaFX 21, OpenStreetMap/Leaflet API, & Supabase)** menjadi **7 Fase Terstruktur** yang selaras 1:1 dengan desain Figma **GUI AksesSetara** (`1280 × 800`), fitur **Sekali Login**, **API Maps Keberadaan Disabilitas**, dan **Fitur Report Eksklusif di Ruang Admin**.

---

## 📌 Ringkasan Status Proyek

- [x] **Fase 1: Setup Proyek Maven JavaFX 21, Design Tokens (`theme.css`), & Model OOP**
- [x] **Fase 2: Sistem Sekali Login (`01-Register` Auto-Login, `02-Login`, & Persistent Session)**
- [x] **Fase 3: Main Shell & Peta Interaktif API Maps (`03-Dashboard-Maps` + Drawers + Rute OSRM)**
- [ ] **Fase 4: Katalog Fasilitas, Filter Chip, Detail Fasilitas, & Preferensi Akses (`04`, `05`, `07`)**
- [ ] **Fase 5: Ruang Admin — Kelola Titik Peta Fasilitas & Laporan Audit Lapangan (`06` + Admin Report)**
- [ ] **Fase 6: Skema SQL 7 Tabel Supabase, RLS, & Koneksi Async `HttpClient` REST API**
- [ ] **Fase 7: Audit Kualitas (Alibaba OCR, Anti-Slop WCAG) & Finalisasi Dokumentasi**

---

## 🚀 Rincian Fase & Checkpoint Pengujian (Bug Hunting)

### FASE 1: Setup Proyek, Design Tokens, & Fondasi Arsitektur OOP
- [x] `pom.xml` dengan Java 21, `javafx-controls`, `javafx-fxml`, `javafx-web` (untuk `WebView` Leaflet Maps), `gson` (JSON), dan `junit-jupiter`.
- [x] Struktur package MVC + Layered (`config`, `enums`, `model`, `api`, `repository`, `service`, `controller`, `navigation`, `util`).
- [x] `theme.css` sesuai palet Figma (`#00105B`, `#6061B6`, `#C9B5E0`, `#FCF9EC`, `#FFFFFF`) dan aset `Logo.png`.
- [x] `App.java` launcher + verifikasi kompilasi Maven.
- **Checkpoint Uji:** `mvn clean compile` & `mvn javafx:run` membuka jendela `1280 × 800` tanpa error.

### FASE 2: Sistem Sekali Login & Autentikasi (`01-Register` & `02-Login`)
- [x] `SessionManager` berbasis `java.util.prefs.Preferences` untuk menyimpan sesi lokal (*Sekali Login*).
- [x] `register.fxml` (`01-Register`): Input Nama, Email, Kata Sandi, dropdown *Preferensi Aksesibilitas*, tombol **"Daftar & Langsung Masuk"** (langsung auto-login ke Dashboard).
- [x] `login.fxml` (`02-Login`): Checkbox *"Ingat sesi saya"*, banner error (`02-Login-Error`), tombol loading spinner (`02-Login-Loading`), dan akses masuk Admin.
- **Checkpoint Uji:** Daftar akun baru $\rightarrow$ langsung masuk Dashboard. Tutup aplikasi lalu jalankan lagi $\rightarrow$ otomatis masuk Dashboard tanpa diminta login ulang!

### FASE 3: Main Shell & Peta Interaktif API Maps (`03-Dashboard-Maps`)
- [x] `main-shell.fxml`: Header `80px` (`Logo`, Global Search, pill `"✓ Sesi Aktif · Tidak perlu login ulang"`, Profil, tombol `Keluar`) + Sidebar Navy `220px` (`RUANG BERSAMA` tanpa menu Report di User).
- [x] `dashboard-maps.fxml` + `leaflet-map.html`: Integrasi **OpenStreetMap + Leaflet.js + OSRM Routing** di `WebView` + fallback skematik offline.
- [x] Layer toggle *Fasilitas Aksesibel* & *Keberadaan Disabilitas*, radar pin berdenyut, Quick Panel `AREA SEKITAR`, serta slide-over **`Drawer-Facility`** dan **`Drawer-Presence`** (`♿ NEEDS ASSISTANCE` + tombol *"Lihat Rute Arah"*).
- **Checkpoint Uji:** Klik pin fasilitas & radar disabilitas di peta $\rightarrow$ drawer geser keluar dari kanan dengan halus; klik *"Lihat Rute Arah"* $\rightarrow$ garis rute muncul di peta.

### FASE 4: Katalog, Detail Fasilitas, & Preferensi Akses (`04`, `05`, `07`)
- [ ] `facility-catalog.fxml` (`04-Facility-Catalog`): Pencarian, dropdown Kategori & Kota, 4 chip filter (`Ramp`, `Lift`, `Toilet Aksesibel`, `Guiding Block`), grid 3 kolom kartu fasilitas, state `Empty` (`Reset semua filter`), dan state `Loading Skeleton`.
- [ ] `facility-detail.fxml` (`05-Facility-Detail`): Alamat & kontak, tabel checklist fitur aksesibilitas (`✓ AVAILABLE`, `? UNKNOWN`, `× UNAVAILABLE`), mini-map koordinat, tombol *"Buka di Peta & Navigasi"* (tanpa tombol Report).
- [ ] `accessibility-preferences.fxml` (`07-Accessibility-Preferences`): Toggle preferensi kebutuhan akses & persetujuan sukarela berbagi titik keberadaan di peta.
- **Checkpoint Uji:** Uji filter chip dan pencarian kata kunci acak untuk memastikan Empty State & Reset Filter berjalan mulus.

### FASE 5: Ruang Admin — Kelola Titik Peta & Laporan Audit (`06-Admin-Dashboard` + Report)
- [ ] `admin-facilities.fxml` (`06-Admin-Dashboard`): 4 kartu KPI, tabel fasilitas (cari, urutkan, paginasi), form *Tambah / Edit Titik Peta* (`Latitude`, `Longitude`, modal klik peta *Admin Coordinate Picker*, checkbox Publikasikan).
- [ ] `admin-reports.fxml`: Menu **`Laporan & Audit`** khusus di sidebar `RUANG ADMIN` untuk membuat & memperbarui status laporan audit lapangan (`SUBMITTED` $\rightarrow$ `IN_REVIEW` $\rightarrow$ `RESOLVED` / `REJECTED`) beserta catatan Admin dan riwayat status.
- **Checkpoint Uji:** Login sebagai Admin $\rightarrow$ pilih titik koordinat dari peta $\rightarrow$ simpan fasilitas baru $\rightarrow$ kelola perubahan status laporan audit.

### FASE 6: Skema SQL 7 Tabel Supabase, RLS, & Integrasi Cloud REST API
- [ ] `database/schema.sql`, `database/rls-policies.sql` (termasuk fungsi RPC `get_public_presence_points` & `update_admin_report_status`), dan `database/seed.sql`.
- [ ] Implementasi penuh `Supabase*Repository` menggunakan `java.net.http.HttpClient` async + fallback mulus ke `Simulation*Repository` jika `.env` belum diisi.
- **Checkpoint Uji:** Pastikan seluruh operasi jaringan non-blocking (UI tidak freeze) dan tidak ada secret/`service_role` di kode aplikasi.

### FASE 7: Audit Kualitas (Alibaba Open Code Review & Anti-Slop) & Finalisasi
- [ ] Unit tests JUnit 5 (perhitungan jarak Haversine, filter fasilitas, manajemen sesi, validasi form, serialisasi JSON).
- [ ] Full code review dengan standar `open-code-review` & `antislop` + dokumentasi lengkap `README.md`.
