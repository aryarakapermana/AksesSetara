# AksesSetara — Technical Design Specification (Desktop JavaFX 21)

**Date:** 2026-12-08  
**Figma Source of Truth:** `GUI AksesSetara` (`fileKey: bRAB1wAlqtH8hr8OCwgKxt`, 57 frames, `1280 × 800` desktop canvas)  
**Target Stack:** Java 21 LTS · JavaFX 21 (FXML + CSS) · Maven · `java.net.http.HttpClient` · Supabase REST API & Auth · Leaflet/OpenStreetMap/OSRM via `JavaFX WebView`

---

## 1. Intent & Background

**AksesSetara** adalah aplikasi desktop berbasis **JavaFX 21** bertema **SDG 10 (Reduced Inequalities)** untuk membantu penyandang disabilitas (pengguna kursi roda, *low vision*, tuli/sulit mendengar) serta pendamping/keluarga menemukan fasilitas umum yang ramah aksesibilitas sekaligus melihat titik keberadaan disabilitas (yang dibagikan atas persetujuan sukarela) pada peta interaktif.

Rancangan ini menyelaraskan spesifikasi akademik PBO (OOP, MVC + Layered Architecture, Repository Pattern, Supabase 7-tabel + RLS) dengan desain Figma `GUI AksesSetara` dan tiga keputusan produk utama:
1. **Sekali Login (*One-Time Login & Persistent Session*):** Registrasi langsung mengaktifkan sesi dan membuka Dashboard tanpa memaksa login ulang; sesi disimpan secara lokal di perangkat agar pengguna *low vision* atau disabilitas motorik tidak terhambat mengetik kredensial berulang kali.
2. **Integrasi API Maps Interaktif:** Menampilkan layer **Fasilitas Aksesibel** dan layer **Keberadaan Disabilitas** (lengkap dengan radar berdenyut, estimasi jarak, rute navigasi, dan pemilih koordinat di Admin).
3. **Pemisahan Fitur Report (Hanya di Ruang Admin):** Seluruh antarmuka pelaporan dihapus dari sisi User/Member agar pengalaman pengguna fokus pada eksplorasi peta dan katalog. Fitur **Laporan & Audit Lapangan** ditempatkan khusus di **Ruang Admin** untuk mencatat dan memperbarui status audit/verifikasi fasilitas.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- Mengimplementasikan aplikasi **Desktop JavaFX 21** yang presisi mengikuti tata letak, tipografi, komponen, dan state interaktif dari desain Figma `GUI AksesSetara` (`1280 × 800`, responsif minimal `1024 × 720`).
- Menerapkan sistem **Sekali Login**:
  - `01-Register`: Tombol *"Daftar & Langsung Masuk"* langsung mengautentikasi pengguna, menyimpan token sesi secara lokal (`java.util.prefs.Preferences`), dan mengarahkan ke Dashboard.
  - `02-Login`: Digunakan hanya sekali saat masuk di perangkat baru, dengan opsi *"Ingat sesi saya"* aktif secara bawaan, banner error (`02-Login-Error`), dan indikator loading (`02-Login-Loading`).
  - Saat aplikasi dibuka kembali, sesi aktif dipulihkan/di-refresh otomatis dan langsung membuka Dashboard dengan indikator header `"✓ Sesi Aktif · Tidak perlu login ulang"`.
- Mengintegrasikan **OpenStreetMap + Leaflet.js + OSRM Routing + Nominatim Geocoding** di dalam `JavaFX WebView` dengan komunikasi dua arah Java $\leftrightarrow$ JavaScript, dilengkapi **Fallback Peta Skematik Kanvas JavaFX** otomatis apabila perangkat sedang offline.
- Menyediakan tampilan **User/Member (`RUANG BERSAMA`)** yang hanya terdiri dari 3 menu utama:
  1. `Peta Aksesibilitas` (`03-Dashboard-Maps` + slide-over `Drawer-Facility` & `Drawer-Presence` + rute arah)
  2. `Katalog Fasilitas` (`04-Facility-Catalog` + filter pencarian/kategori/kota/chip aksesibilitas + state `Empty` & `Skeleton Loading`)
  3. `Preferensi Akses` (`07-Accessibility-Preferences` + persetujuan berbagi titik keberadaan & status butuh pendamping)
  ditambah halaman `Detail Fasilitas` (`05-Facility-Detail`).
- Menyediakan tampilan **Admin (`RUANG ADMIN`)** yang menambahkan 2 menu pengelolaan:
  4. `Kelola Fasilitas` (`06-Admin-Dashboard`: 4 kartu KPI, tabel fasilitas dengan pencarian/pengurutan/paginasi, form *Tambah / Edit Titik Peta* + modal *Coordinate Picker*)
  5. `Laporan & Audit` (Manajemen laporan audit/verifikasi lapangan oleh Admin dengan alur status `SUBMITTED` $\rightarrow$ `IN_REVIEW` $\rightarrow$ `RESOLVED` / `REJECTED` dan riwayat perubahan status).
- Mematuhi prinsip OOP penuh (Encapsulation, Abstraction, Polymorphism via Repository interfaces, Layered Architecture: `FXML/CSS -> Controller -> Service -> Repository -> HttpClient -> Supabase REST API`).

### Non-Goals
- Aplikasi Mobile (Android/iOS) atau Web (React/Next.js).
- Formulir kirim laporan atau halaman *"Laporan Saya"* di sisi User/Member (`my-reports.fxml` tidak dibuat).
- Koneksi database langsung via JDBC (seluruh komunikasi database wajib melalui HTTPS REST API Supabase, atau fallback repository simulasi saat offline/demo tanpa `.env`).
- Penambahan tabel ke-8 di luar 7 tabel baseline Supabase.

### Anti-Goals (Kegagalan Kualitas yang Wajib Dicegah)
- Memblokir *JavaFX Application Thread* saat melakukan HTTP request (menyebabkan UI *freeze*).
- Menggunakan warna Accent Lavender (`#C9B5E0`) untuk teks kecil di atas Background Cream (`#FCF9EC`).
- Menampilkan status hanya dengan warna tanpa ikon dan teks (`✓ AVAILABLE`, `? UNKNOWN`, `× UNAVAILABLE`, `♿ NEEDS ASSISTANCE`).
- Menyimpan `service_role` key, password database, atau mencetak JWT access token ke log terminal.
- Membiarkan tombol atau filter UI tidak berfungsi (*dead buttons*).

---

## 3. Constraints & Color / Design Tokens

### 3.1 Strict Color Palette
| Token | HEX | Penggunaan Utama |
|---|---|---|
| Primary / Navy | `#00105B` | Sidebar (`220px`), primary button, heading, seluruh body text utama di atas Cream/Putih |
| Secondary / Indigo | `#6061B6` | Menu sidebar aktif, hover button, focus ring (`2px`), teks link aksi, pin lokasi pengguna |
| Accent / Lavender | `#C9B5E0` | Label seksi sidebar di atas Navy (`RUANG BERSAMA` / `RUANG ADMIN`), ring luar radar keberadaan disabilitas, highlight dekoratif |
| Background / Cream | `#FCF9EC` | Background utama workspace, pill indikator sesi aktif, kartu metrik sekunder |
| Surface / White | `#FFFFFF` | Header atas (`80px`), kartu konten, drawer detail, input form (border `rgba(0, 16, 91, 0.12)`, radius `12px`) |
| Semantic Badge Tints | `#E6F2E9` / `#F5EFE0` / `#FCE8E8` | Background lembut badge `✓ AVAILABLE`, `? UNKNOWN`, `× UNAVAILABLE` dengan teks kontras tinggi `#00105B` / `#7A1C1C` |

### 3.2 Motion & Accessibility Standards
- Transisi perpindahan halaman dan kemunculan drawer menggunakan animasi halus JavaFX (`FadeTransition` `200ms` & `TranslateTransition` `260ms` `Interpolator.EASE_OUT`).
- Pin radar keberadaan disabilitas memiliki animasi pulse lembut (`ScaleTransition` / CSS keyframe di Leaflet `1200ms`).
- Seluruh kontrol mendukung navigasi `Tab` keyboard dengan focus border `#6061B6` setebal `2px`.

---

## 4. Architectural Approaches Considered & Selected

### 4.1 Maps API Engine
1. **Opsi A (Dipilih): `JavaFX WebView` + Leaflet.js + OpenStreetMap Tile API + OSRM Routing + Fallback Skematik JavaFX**
   - *Alasan pemilihan:* Menampilkan peta jalan asli secara interaktif (zoom, pan, rute navigasi nyata, dan klik peta untuk memilih Latitude/Longitude di Admin) tanpa memerlukan kartu kredit atau API key berbayar, mendukung styling marker HTML/CSS identik dengan Figma, dan tetap aman saat demo offline berkat fallback peta skematik JavaFX.
2. **Opsi B (Ditolak): Google Maps JavaScript API**
   - *Trade-off:* Membutuhkan Google Cloud Billing aktif dan rawan kuota/key error saat dijalankan di perangkat penguji/dosen.
3. **Opsi C (Ditolak sebagai mode tunggal): Kanvas Skematik Statis Saja**
   - *Trade-off:* Tidak memenuhi kebutuhan integrasi API Maps nyata; hanya dipakai sebagai *offline fallback* otomatis pada Opsi A.

### 4.2 Admin-Only Report Architecture
1. **Opsi A (Dipilih): Menu `Laporan & Audit` Eksklusif di Ruang Admin Berbasis Tabel `reports` & `report_status_history`**
   - *Alasan pemilihan:* Menjaga keutuhan **7 tabel relasional Supabase** sesuai spesifikasi PBO tanpa membebani User/Member dengan fitur laporan. Admin menggunakan modul ini untuk membuat dan memperbarui tiket audit/verifikasi lapangan fasilitas umum secara atomik.
2. **Opsi B (Ditolak): Halaman Statistik Read-Only Tanpa Tabel `reports`**
   - *Trade-off:* Membuat 2 dari 7 tabel database (`reports` dan `report_status_history`) tidak terpakai dalam arsitektur OOP aplikasi.

---

## 5. Database Design (Exact 7 Supabase PostgreSQL Tables)

Tetap menggunakan **tepat 7 tabel** dengan penambahan atribut koordinat dan preferensi/persetujuan keberadaan yang selaras dengan desain Figma:

1. **`users`**
   - `user_id` (`UUID`, PK, FK $\rightarrow$ `auth.users.id`)
   - `full_name` (`TEXT`, NOT NULL)
   - `email` (`TEXT`, UNIQUE, NOT NULL)
   - `role` (`TEXT`, CHECK `IN ('ADMIN', 'MEMBER')`, DEFAULT `'MEMBER'`)
   - `accessibility_preference` (`TEXT`, CHECK `IN ('WHEELCHAIR', 'LOW_VISION', 'HEARING', 'COMPANION')`, DEFAULT `'WHEELCHAIR'`)
   - `share_presence` (`BOOLEAN`, DEFAULT `FALSE`) — izin sukarela menampilkan titik keberadaan
   - `presence_lat` (`DOUBLE PRECISION`, NULLABLE)
   - `presence_lng` (`DOUBLE PRECISION`, NULLABLE)
   - `assistance_status` (`TEXT`, CHECK `IN ('NONE', 'NEEDS_ASSISTANCE', 'ASSISTED')`, DEFAULT `'NONE'`)
   - `is_active` (`BOOLEAN`, DEFAULT `TRUE`)
   - `created_at` (`TIMESTAMPTZ`, DEFAULT `NOW()`)
   - `updated_at` (`TIMESTAMPTZ`, DEFAULT `NOW()`)
   - *Privasi & RLS:* Pengguna hanya dapat membaca/mengubah baris profilnya sendiri (Admin dapat membaca metrik/daftar). Untuk peta keberadaan disabilitas publik, disediakan PostgreSQL `SECURITY DEFINER` RPC `get_public_presence_points()` yang **hanya** mengembalikan titik anonim `(presence_id_hash, accessibility_preference, presence_lat, presence_lng, assistance_status, updated_at)` bagi baris dengan `share_presence = TRUE AND is_active = TRUE` — tanpa pernah membocorkan nama atau email pengguna.

2. **`facility_categories`**
   - `category_id` (`BIGSERIAL`, PK)
   - `category_name` (`TEXT`, UNIQUE, NOT NULL) — Seed: *Transportasi, Rumah Sakit, Ruang Publik, Pendidikan*
   - `description` (`TEXT`)

3. **`facilities`**
   - `facility_id` (`BIGSERIAL`, PK)
   - `category_id` (`BIGINT`, FK $\rightarrow$ `facility_categories.category_id`)
   - `created_by` (`UUID`, FK $\rightarrow$ `users.user_id`, NULLABLE)
   - `facility_name` (`TEXT`, NOT NULL)
   - `address` (`TEXT`, NOT NULL)
   - `city` (`TEXT`, NOT NULL)
   - `description` (`TEXT`)
   - `phone` (`TEXT`)
   - `latitude` (`DOUBLE PRECISION`, NOT NULL)
   - `longitude` (`DOUBLE PRECISION`, NOT NULL)
   - `publication_status` (`TEXT`, CHECK `IN ('PENDING', 'PUBLISHED', 'ARCHIVED')`, DEFAULT `'PENDING'`) *(Catatan UI: `PENDING` ditampilkan sebagai badge `? Draft` sesuai Figma `06-Admin-Dashboard`)*
   - `created_at`, `updated_at` (`TIMESTAMPTZ`)

4. **`accessibility_features`**
   - `feature_id` (`BIGSERIAL`, PK)
   - `feature_code` (`TEXT`, UNIQUE, NOT NULL) — Seed: `RAMP`, `LIFT`, `ACCESSIBLE_TOILET`, `GUIDING_BLOCK`, `BRAILLE`, `AUDIO_LOOP`
   - `feature_name` (`TEXT`, NOT NULL) — *Ramp, Lift, Toilet Aksesibel, Guiding Block, Informasi Braille, Loop pendengaran*
   - `description` (`TEXT`)

5. **`facility_accessibility`**
   - `facility_id` (`BIGINT`, FK $\rightarrow$ `facilities.facility_id` ON DELETE CASCADE)
   - `feature_id` (`BIGINT`, FK $\rightarrow$ `accessibility_features.feature_id` ON DELETE CASCADE)
   - `availability` (`TEXT`, CHECK `IN ('AVAILABLE', 'UNAVAILABLE', 'UNKNOWN')`, DEFAULT `'UNKNOWN'`)
   - `notes` (`TEXT`)
   - Primary Key gabungan: `(facility_id, feature_id)`

6. **`reports`** *(Khusus Admin — Laporan & Audit Lapangan)*
   - `report_id` (`BIGSERIAL`, PK)
   - `user_id` (`UUID`, FK $\rightarrow$ `users.user_id`) — Admin pencatat audit
   - `facility_id` (`BIGINT`, FK $\rightarrow$ `facilities.facility_id` ON DELETE CASCADE)
   - `report_type` (`TEXT`, NOT NULL) — mis. `AUDIT_LAPANGAN`, `VERIFIKASI_FASILITAS`, `PEMANTAUAN_TITIK_AKSES`
   - `description` (`TEXT`, NOT NULL)
   - `status` (`TEXT`, CHECK `IN ('SUBMITTED', 'IN_REVIEW', 'RESOLVED', 'REJECTED')`, DEFAULT `'SUBMITTED'`)
   - `admin_note` (`TEXT`)
   - `reviewed_by` (`UUID`, FK $\rightarrow$ `users.user_id`, NULLABLE)
   - `created_at`, `updated_at` (`TIMESTAMPTZ`)
   - *RLS:* Hanya role `ADMIN` yang memiliki kebijakan `SELECT`, `INSERT`, `UPDATE` pada tabel `reports` dan `report_status_history`.

7. **`report_status_history`**
   - `history_id` (`BIGSERIAL`, PK)
   - `report_id` (`BIGINT`, FK $\rightarrow$ `reports.report_id` ON DELETE CASCADE)
   - `changed_by` (`UUID`, FK $\rightarrow$ `users.user_id`)
   - `old_status` (`TEXT`)
   - `new_status` (`TEXT`, NOT NULL)
   - `note` (`TEXT`)
   - `changed_at` (`TIMESTAMPTZ`, DEFAULT `NOW()`)
   - Diperbarui secara atomik melalui fungsi PostgreSQL RPC `update_admin_report_status(p_report_id, p_new_status, p_note)`.

---

## 6. Software Architecture & Package Structure

```text
AksesSetara/
├── pom.xml
├── README.md
├── .gitignore
├── .env.example
├── database/
│   ├── schema.sql
│   ├── rls-policies.sql
│   └── seed.sql
├── docs/
│   ├── API_ARCHITECTURE_REPORT.md
│   └── superpowers/specs/2026-12-08-aksessetara-javafx-design.md
└── src/
    ├── main/
    │   ├── java/com/aksessetara/
    │   │   ├── App.java
    │   │   ├── config/          (SupabaseConfig, AppConfig)
    │   │   ├── enums/           (UserRole, AccessibilityPreference, AssistanceStatus, PublicationStatus, AvailabilityStatus, ReportStatus)
    │   │   ├── model/           (User, FacilityCategory, Facility, AccessibilityFeature, FacilityAccessibility, PresencePoint, Report, ReportStatusHistory)
    │   │   ├── api/             (SupabaseHttpClient, AuthApiClient, OsmApiClient, JsonUtil, ApiException)
    │   │   ├── repository/
    │   │   │   ├── interfaces/  (UserRepository, FacilityRepository, CategoryRepository, FeatureRepository, PresenceRepository, ReportRepository)
    │   │   │   ├── supabase/    (Implementasi REST API Supabase)
    │   │   │   └── fallback/    (In-memory simulation seed repository ketika .env belum diset / offline)
    │   │   ├── service/         (AuthService, SessionManager, FacilityService, MapService, PreferenceService, AdminReportService)
    │   │   ├── controller/      (RegisterController, LoginController, MainShellController, DashboardMapsController, FacilityCatalogController, FacilityDetailController, PreferencesController, AdminFacilityController, AdminReportController)
    │   │   ├── navigation/      (ViewNavigator)
    │   │   └── util/            (DistanceCalculator, AsyncUiRunner, ValidationUtil)
    │   └── resources/
    │       ├── fxml/            (register.fxml, login.fxml, main-shell.fxml, dashboard-maps.fxml, facility-catalog.fxml, facility-detail.fxml, accessibility-preferences.fxml, admin-facilities.fxml, admin-reports.fxml)
    │       ├── css/theme.css
    │       ├── map/leaflet-map.html
    │       └── images/logo.png
    └── test/java/com/aksessetara/
```

### Builder Decisions (Settled Implementation Calls)
1. **Penentuan Titik "Lokasi Anda" & Koordinat `presence_lat`/`presence_lng` di Desktop (Builder Call):**
   - Karena perangkat desktop/laptop tidak memiliki sensor GPS bawaan yang konsisten di `WebView`, titik awal `"Lokasi Anda"` disetel ke pusat referensi Jakarta Pusat (`-6.1950, 106.8200` — selaras dengan jarak `450 m` ke MRT Bundaran HI pada Figma), disertai pemilih preset kota (`City selector`) serta kemampuan **geser/klik pin "Lokasi Anda"** secara interaktif di peta.
   - Ketika pengguna mengaktifkan toggle `share_presence = TRUE` pada `07-Accessibility-Preferences`, koordinat aktif pengguna tersebut otomatis disimpan ke `users.presence_lat` dan `users.presence_lng` (beserta pilihan status `NONE` vs `NEEDS_ASSISTANCE`).
2. **Cakupan CRUD di `RUANG ADMIN -> Kelola Fasilitas` (Builder Call):**
   - Form *Tambah / Edit Titik Peta* di `admin-facilities.fxml` dilengkapi editor ringkas untuk mengubah keenam status fitur aksesibilitas (`AVAILABLE`, `UNAVAILABLE`, `UNKNOWN`) beserta `notes` pada tabel `facility_accessibility` (serta aksi arsipkan/ubah status publikasi), sehingga fasilitas baru langsung terhubung penuh dengan filter chip katalog dan halaman detail.
   - Agar tetap memenuhi rubrik penilaian PBO Master Brief tanpa merusak tata letak sidebar Figma, di bagian atas workspace `Kelola Fasilitas` disediakan sub-tab ringkas: **`Fasilitas & Titik Peta`** (utama, sesuai Figma `06-Admin-Dashboard`), **`Kategori`**, dan **`Fitur Aksesibilitas`** untuk operasi CRUD data master.
3. **Relasi `Laporan & Audit` Admin dengan Status Publikasi Fasilitas (Builder Call):**
   - Perubahan status pada `admin-reports.fxml` (`SUBMITTED` $\rightarrow$ `IN_REVIEW` $\rightarrow$ `RESOLVED` / `REJECTED`) dieksekusi secara atomik pada tabel `reports` dan `report_status_history` melalui RPC `update_admin_report_status(p_report_id, p_new_status, p_note)`. Saat menyelesaikan tiket (`RESOLVED`), Admin diberi checkbox opsional *"Sekaligus publikasikan fasilitas terkait"* yang memanggil pembaruan `publication_status = 'PUBLISHED'`.
4. **Ketahanan Sesi & Mode Offline Saat `.env` Terkonfigurasi (Builder Call):**
   - `SessionManager` menyimpan cache profil `User` bersama `access_token` dan `refresh_token` di `java.util.prefs.Preferences` (`com/aksessetara/session`). Jika saat startup koneksi internet terputus sehingga refresh token gagal karena *network timeout*, sesi lokal tetap dipertahankan (tidak dipaksa logout).
   - Jika `.env` berisi `SUPABASE_URL` dan `SUPABASE_ANON_KEY`, aplikasi memakai `Supabase*Repository` sebagai sumber utama. Apabila koneksi jaringan gagal di tengah jalan (atau `.env` kosong), sistem menampilkan banner non-blocking `"Mode Offline / Simulasi (Read-Only)"` dengan tombol *"Coba Lagi"* dan memakai fallback `Simulation*Repository` bereferensi data Figma sehingga peta skematik offline tetap menampilkan seluruh pin saat demo.
5. **Concurrency (Builder Call):**
   - Semua pemanggilan `Service` mengembalikan `CompletableFuture<T>` menggunakan executor background, dan seluruh pembaruan komponen UI dibungkus melalui helper `AsyncUiRunner.runOnUi(...)` (`Platform.runLater`).
