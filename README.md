# AksesSetara

Aplikasi desktop **JavaFX 21** bertema **SDG 10: Reduced Inequalities (Mengurangi Kesenjangan)** untuk membantu penyandang disabilitas dan pendamping menemukan fasilitas umum yang ramah akses sekaligus melihat titik keberadaan pengguna disabilitas di sekitar mereka.

---

## Masalah yang Diangkat

1. **Minimnya informasi aksesibilitas yang jelas** — Penyandang disabilitas (pengguna kursi roda, penglihatan rendah, tuli/sulit mendengar) sering kesulitan memastikan ketersediaan *ramp*, *lift*, *toilet aksesibel*, *guiding block*, *Braille*, *BISINDO*, *audio loop*, atau *Ruang Sela* sebelum berangkat. Fasilitas tanpa bukti fitur dipotong dari tampilan publik, tingkat keandalan data dibedakan jujur (`Terverifikasi` vs `Data Sebagian`), dan fitur yang belum terdata ditandai jelas sebagai `Belum ada data`.
2. **Hambatan login berulang & aksesibilitas aplikasi (WCAG 2.1)** — AksesSetara menerapkan **Sekali Login**, navigasi penuh dengan *keyboard* (`Tab`/`Enter`/`Space`), label pembaca layar (`accessibleText`) di seluruh kontrol interaktif, **Skala Teks (100% / 125% / 150%)**, **Mode Kontras Tinggi**, dan **Kurangi Gerakan/Animasi**.
3. **Navigasi lokasi & berbagi lokasi berbasis privasi** — Memadukan **OpenStreetMap + Leaflet + OSRM** dengan transparansi bahwa rute memakai profil pejalan kaki umum (belum menjamin jalur bebas tangga), fallback peta skematik ilustrasi saat luring, serta fitur **Berbagi Lokasi (opsional)** yang mengaburkan koordinat ±100 m, memutar ID tiap jam, dan kedaluwarsa otomatis setelah 6 jam.
4. **Pemisahan fitur Report khusus Admin** — Antarmuka pengguna tetap bersih tanpa form laporan, sementara **Ruang Admin** memiliki modul pengelolaan titik peta fasilitas dan **Laporan & Audit Lapangan** dengan riwayat status.

---

## Teknologi & API yang Dipakai

- **Bahasa & UI:** Java 21 LTS, JavaFX 21 (FXML + CSS)
- **Build Tool:** Apache Maven
- **Peta & Rute:** OpenStreetMap Tile API, Leaflet.js (`JavaFX WebView`), OSRM Routing API, Nominatim Geocoding API (+ fallback kanvas skematik offline)
- **Backend & Database:** Supabase Auth (`GoTrue`) & PostgreSQL REST API (`PostgREST` + RPC) via `java.net.http.HttpClient`
- **Testing:** JUnit 5

---

## Struktur Folder Proyek

```text
AksesSetara/
├── pom.xml                                  # Konfigurasi Maven & dependensi JavaFX 21
├── .env.example                             # Contoh konfigurasi SUPABASE_URL & SUPABASE_ANON_KEY
├── Logo.png                                 # Aset logo utama
├── PROJECT_ROADMAP.md                       # Daftar 7 fase pengerjaan & checklist uji coba
├── AksesSetara_Project_Brief_Antigravity.md # Spesifikasi proyek
├── database/
│   ├── schema.sql                           # Skema 7 tabel PostgreSQL
│   ├── rls-policies.sql                     # Kebijakan RLS & RPC aman
│   └── seed.sql                             # Data awal kategori, fitur, & fasilitas Jakarta Pusat
├── docs/                                    # Desain arsitektur, rencana fase, & laporan API Pitch Deck
└── src/
    ├── main/
    │   ├── java/com/aksessetara/
    │   │   ├── App.java                     # Entry point JavaFX (Sekali Login auto-restore)
    │   │   ├── api/                         # HttpClient Supabase, OSRM, Nominatim, & JSON helper
    │   │   ├── config/                      # AppConfig, SupabaseConfig, AppContext
    │   │   ├── controller/                  # Controller FXML (Auth, Maps, Katalog, Detail, Preferensi, Admin)
    │   │   ├── enums/                       # Role, status akses, preferensi, bantuan, & laporan
    │   │   ├── model/                       # Model domain OOP
    │   │   ├── navigation/                  # ViewNavigator (transisi halaman)
    │   │   ├── repository/                  # Interface, implementasi Supabase REST, & fallback Simulasi
    │   │   ├── service/                     # Auth, SessionManager, Facility, Map, Preference, AdminReport
    │   │   └── util/                        # Haversine DistanceCalculator, AsyncUiRunner, ValidationUtil
    │   └── resources/
    │       ├── css/theme.css                # Palet warna resmi (#00105B, #6061B6, #C9B5E0, #FCF9EC)
    │       ├── fxml/                        # Tampilan UI lengkap (Register, Login, Shell, Maps, Katalog, Detail, Preferensi, Admin)
    │       ├── map/leaflet-map.html         # Engine peta interaktif OpenStreetMap + Leaflet
    │       └── images/                      # Ikon & logo aplikasi
    └── test/java/com/aksessetara/           # Unit test JUnit 5 (23 test cases)
```

---

## Cara Menjalankan di Komputer Lokal

Pastikan sudah terpasang **JDK 21** dan **Apache Maven 3.9+**.

1. **Jalankan unit test:**
   ```bash
   mvn clean test
   ```
2. **Jalankan aplikasi desktop:**
   ```bash
   mvn javafx:run
   ```
3. *(Opsional)* **Hubungkan ke Supabase Cloud:** Salin `.env.example` menjadi `.env`, isi `SUPABASE_URL` dan `SUPABASE_ANON_KEY`, lalu jalankan SQL di folder `database/` (`schema.sql` $\rightarrow$ `rls-policies.sql` $\rightarrow$ `seed.sql`). Tanpa `.env`, aplikasi tetap berjalan mulus dalam **Mode Simulasi**.
