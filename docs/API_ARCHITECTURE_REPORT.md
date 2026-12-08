# Laporan Arsitektur & Daftar API — AksesSetara (Bahan Presentasi Pitch Deck)

Dokumen ini merangkum seluruh **Application Programming Interface (API)** yang digunakan pada aplikasi desktop **AksesSetara (Java 21 & JavaFX 21)** sebagai bahan penjelasan teknis pada slide **Pitch Deck** dan sesi tanya-jawab dosen mata kuliah **Pemrograman Berorientasi Objek (PBO)**.

---

## 1. Ringkasan Eksekutif untuk Slide Pitch Deck

> **Mengapa AksesSetara menggunakan arsitektur berbasis REST API & Open Geospatial API?**
> 1. **Keamanan Aplikasi Desktop:** Aplikasi desktop tidak boleh menyimpan password database secara langsung (tanpa JDBC). Seluruh akses data melewati **HTTPS REST API** dengan proteksi **Row Level Security (RLS)**.
> 2. **100% Open & Bebas Biaya Berlangganan:** Peta interaktif, rute aksesibilitas, dan pencari koordinat menggunakan ekosistem **OpenStreetMap + Leaflet + OSRM** tanpa ketergantungan API Key berbayar/kartu kredit.
> 3. **Non-Blocking & Responsif:** Dipanggil secara asynchronous menggunakan **`java.net.http.HttpClient`** (`CompletableFuture`) di Java 21 sehingga antarmuka JavaFX tidak pernah *freeze*.

---

## 2. Tabel Ringkas Daftar API (Siap Salin ke Slide Pitch Deck)

| No | Nama API / Layanan | Kategori | Fungsi di AksesSetara | Biaya / Auth |
|---|---|---|---|---|
| **1** | **Supabase Auth API (`GoTrue`)** | Autentikasi & Sesi | Registrasi, *Sekali Login* (*Auto-Login*), dan *Refresh Token* otomatis agar pengguna disabilitas tidak perlu login berulang. | Gratis (`Anon Key` + `JWT Bearer`) |
| **2** | **Supabase Data REST API (`PostgREST`)** | Cloud Database API | Membaca & mengelola 7 tabel PostgreSQL (fasilitas, fitur aksesibilitas, titik keberadaan disabilitas anonim, serta laporan audit Admin). | Gratis (`Anon Key` + `RLS Policy`) |
| **3** | **OpenStreetMap (OSM) Tile API & Leaflet.js** | Peta Visual Interaktif | Menampilkan peta jalan nyata di dalam `JavaFX WebView`, toggle layer *Fasilitas* vs *Keberadaan Disabilitas*, radar pin berdenyut, dan *Coordinate Picker* Admin. | 100% Gratis (Open Data) |
| **4** | **OSRM Routing API (`project-osrm.org`)** | Navigasi & Rute | Menghitung jarak tempuh dan menggambar garis rute arah dari lokasi pengguna ke fasilitas ramah disabilitas atau titik pengguna yang butuh pendamping. | 100% Gratis (Public HTTP REST) |
| **5** | **Nominatim Geocoding API (OSM)** | Pencarian Koordinat | Mengubah pencarian nama lokasi/jalan menjadi koordinat `Latitude, Longitude` (*Forward & Reverse Geocoding*). | 100% Gratis (`User-Agent` Header) |

---

## 3. Penjelasan Detail Tiap API (Untuk Sesi Tanya-Jawab Dosen)

### 3.1 Supabase Auth REST API (`/auth/v1`)
 Digunakan oleh `AuthApiClient` dan `SessionManager` untuk fitur **Sekali Login**:
- `POST /auth/v1/signup` — Mendaftarkan pengguna baru beserta preferensi aksesibilitas, lalu langsung mengembalikan sesi aktif (*Auto-Login* ke Dashboard).
- `POST /auth/v1/token?grant_type=password` — Login pertama kali di perangkat baru.
- `POST /auth/v1/token?grant_type=refresh_token` — Memperbarui token sesi secara otomatis di latar belakang setiap kali aplikasi dibuka kembali sehingga pengguna tidak dihadang halaman login.
- `POST /auth/v1/logout` — Mengakhiri sesi ketika pengguna menekan tombol **Keluar** di Header kanan atas.

### 3.2 Supabase PostgREST Data & RPC API (`/rest/v1`)
Digunakan oleh layer **Repository (`Supabase*Repository`)** sebagai pengganti JDBC:
- `GET /rest/v1/facilities?select=*,facility_categories(*),facility_accessibility(*,accessibility_features(*))` — Mengambil katalog fasilitas publik beserta kategori, koordinat peta, dan status fitur aksesibilitas (`AVAILABLE`, `UNAVAILABLE`, `UNKNOWN`).
- `POST /rest/v1/rpc/get_public_presence_points` — Memanggil fungsi PostgreSQL aman untuk mengambil titik keberadaan pengguna disabilitas yang telah menyalakan izin berbagi lokasi (`share_presence = true`) **tanpa mengekspos nama/email pribadi** (*Privacy-by-Design*).
- `POST / & PATCH /rest/v1/facilities` — Digunakan di **Ruang Admin** untuk menambah/mengedit fasilitas serta memperbarui titik koordinat peta (`latitude`, `longitude`).
- `GET / & POST /rest/v1/reports` & `POST /rest/v1/rpc/update_admin_report_status` — Digunakan khusus di **Ruang Admin** untuk mencatat laporan audit lapangan dan menyimpan riwayat perubahan status ke `report_status_history` secara atomik.

### 3.3 OpenStreetMap Tile API + Leaflet.js (`JavaFX WebView` Bridge)
- **Endpoint Tile:** `https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png`
- **Integrasi OOP di JavaFX:** Komponen `WebView` memuat engine peta `leaflet-map.html` dan berkomunikasi dua arah dengan JavaFX Controller (`WebEngine.executeScript(...)` dan Java callback `JSObject`).
- **Fitur Interaktif:**
  - Klik pin fasilitas di peta $\rightarrow$ membuka panel slide-over **`Drawer-Facility`** di JavaFX.
  - Klik radar berdenyut keberadaan disabilitas $\rightarrow$ membuka **`Drawer-Presence`** (`♿ NEEDS ASSISTANCE`).
  - Klik peta di Ruang Admin $\rightarrow$ mengisi kolom `Latitude` dan `Longitude` secara otomatis.
  - **Ketahanan Offline:** Jika koneksi internet mati saat presentasi, sistem otomatis beralih ke **Peta Skematik Vektor JavaFX** sehingga aplikasi tetap berjalan 100% tanpa error.

### 3.4 OSRM (Open Source Routing Machine) API
- **Endpoint:** `GET https://router.project-osrm.org/route/v1/foot/{lngAsal},{latAsal};{lngTujuan},{latTujuan}?overview=full&geometries=geojson`
- **Fungsi:** Saat pengguna menekan tombol **"Lihat Rute Arah"** atau **"Buka di Peta & Navigasi"**, aplikasi mengambil jalur jalan kaki nyata (*GeoJSON LineString*) dan menggambar garis rute berwarna Indigo (`#6061B6`) di atas peta beserta jarak meter/kilometer.
- **Fallback Offline:** Menghitung jarak garis lurus menggunakan rumus matematika **Haversine** di class `DistanceCalculator.java`.

### 3.5 Nominatim OpenStreetMap Geocoding API
- **Endpoint:** `GET https://nominatim.openstreetmap.org/search?format=json&q={query}&countrycodes=id`
- **Fungsi:** Membantu pencarian lokasi jalan/area di kotak pencarian peta global dan memvalidasi alamat fasilitas ketika Admin memilih titik koordinat baru.

---

## 4. Alur Arsitektur PBO (Bagaimana API Dipanggil dalam Kode Java)

```text
[ JavaFX View (FXML + CSS + WebView Leaflet) ]
                     │
                     ▼  (Event UI / Klik Pin / Filter)
         [ JavaFX Controller Layer ]
                     │
                     ▼  (CompletableFuture Async)
             [ Service Layer ]  ──► Validasi Role, Sesi Sekali Login, Hitung Jarak
                     │
                     ▼  (Polymorphism via Interface)
      [ Repository Interface Layer ]
          ┌──────────┴──────────┐
          ▼                     ▼
[ SupabaseRepository ]  [ SimulationRepository ] (Fallback Offline)
          │
          ▼  (java.net.http.HttpClient + Gson JSON)
[ Supabase Auth/REST API + OSRM / Nominatim / OSM ]
```

**Poin Nilai Plus PBO yang Bisa Disampaikan Saat Presentasi:**
1. **Abstraction & Polymorphism:** Controller dan Service tidak bergantung langsung pada URL API, melainkan memanggil `FacilityRepository` / `PresenceRepository` (Interface).
2. **Encapsulation & Security:** Kredensial publik dibaca dari `.env` melalui `SupabaseConfig`, token sesi dikelola tertutup oleh `SessionManager`, dan identitas penyandang disabilitas di peta dianonimkan demi keamanan pengguna.
3. **Multithreading / Asynchronous Programming:** Seluruh request HTTP berjalan di background thread dan memperbarui UI melalui `Platform.runLater()`, menjaga frame rate animasi JavaFX tetap mulus.
