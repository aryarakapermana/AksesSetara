# AksesSetara

Aplikasi desktop **JavaFX 21** bertema **SDG 10: Reduced Inequalities (Mengurangi Kesenjangan)** untuk membantu penyandang disabilitas dan pendamping menemukan fasilitas publik yang ramah akses, menyimpan tempat favorit dengan catatan pribadi, serta melihat perkiraan titik berbagi lokasi secara aman.

> **Ingin langsung mencoba di Windows (tanpa perlu install Java)?**
> Unduh paket siap pakai **`AksesSetara-v1.0.0-Windows-Portable.zip`** di halaman [**GitHub Releases**](https://github.com/aryarakapermana/AksesSetara/releases/latest), ekstrak ZIP-nya, lalu klik dua kali **`AksesSetara.exe`**.

---

## Masalah yang Diangkat & Solusi

1. **Minimnya informasi aksesibilitas yang jelas** — Penyandang disabilitas (pengguna kursi roda, penglihatan rendah, tuli/sulit mendengar, dan pendamping) sering kesulitan memastikan ketersediaan *Ramp*, *Lift*, *Toilet Aksesibel*, *Guiding Block*, *Braille*, *BISINDO*, *Audio Loop*, atau *Ruang Sela* sebelum berangkat. Setiap fitur dilengkapi **ikon vektor `SVGPath`** agar mudah dikenali sekilas, tingkat keandalan data dibedakan jujur (`Terverifikasi` vs `Data Sebagian`), dan fitur yang belum terdata ditandai `Belum ada data`.
2. **Hambatan login berulang & aksesibilitas aplikasi (WCAG 2.1)** — Menerapkan **Sekali Login** dengan desain *split-screen* ramah baca, navigasi *keyboard* (`Tab`/`Enter`/`Space`), label pembaca layar (`accessibleText`), **Skala Teks (100% / 125% / 150%)**, **Mode Kontras Tinggi**, **Kurangi Gerakan**, serta kartu profil di header dengan unggah foto profil.
3. **Navigasi lokasi & privasi berbagi lokasi** — Memadukan **OpenStreetMap + Leaflet + OSRM** (dengan penjelasan transparan bahwa rute memakai profil pejalan kaki umum serta panel status saat koneksi peta terputus), serta **Berbagi Lokasi (opsional)** yang mengaburkan koordinat ±110 m, memutar hash ID tiap jam, dan kedaluwarsa otomatis setelah 6 jam.
4. **Fasilitas Favorit & pemisahan peran Admin vs Pengguna (RBAC)** — Pengguna (`MEMBER`) memiliki **4 menu** (*Peta Aksesibilitas*, *Katalog Fasilitas*, *Fasilitas Favorit* lengkap dengan catatan akses pribadi, dan *Preferensi Akses*), sedangkan **Admin** fokus pada **Kelola Fasilitas** (CRUD fasilitas, kategori, fitur, serta *Coordinate Picker*) tanpa preferensi disabilitas maupun favorit pribadi.

---

## Fitur & Tampilan Aplikasi

### 1. Autentikasi Split-Screen & Sekali Login
Tampilan masuk dan pendaftaran dengan tata letak dua kolom yang mudah dibaca, tombol tampilkan/sembunyikan kata sandi, pilihan preferensi disabilitas sejak registrasi, serta opsi **Ingat Sesi Saya (Sekali Login)** agar pengguna tidak perlu login berulang di perangkat yang sama.

| Halaman Masuk | Halaman Daftar |
| :---: | :---: |
| ![Halaman Masuk AksesSetara](docs/screenshots/01-login.png) | ![Halaman Daftar AksesSetara](docs/screenshots/02-register.png) |

### 2. Peta Aksesibilitas Interaktif (OpenStreetMap + Leaflet)
Menampilkan sebaran fasilitas publik beserta indikator tingkat keandalan data, titik berbagi lokasi sukarela (±100 m), pilihan kota acuan, saringan **Sesuai Profil Saya**, mode **Geser Lokasi Acuan** (seret pin langsung di peta tanpa GPS desktop), tombol **Lihat Semua**, serta panel kanan dengan rekomendasi terdekat yang dapat diakses lewat keyboard (`Tab`/`Enter`).

![Peta Aksesibilitas Interaktif](docs/screenshots/03-dashboard-maps.png)

### 3. Detail Fasilitas di Peta, Popover Status Fitur & Rute Pejalan Kaki (OSRM)
Saat pin fasilitas dipilih, panel geser menampilkan ringkasan kelengkapan fitur (`Terverifikasi` vs `Data Sebagian`), tanggal pemeriksaan terakhir, tombol simpan favorit cepat, **popover keterangan detail** pada setiap ikon status fitur (saat diarahkan atau diklik), serta estimasi **rute pejalan kaki OSRM** lengkap dengan catatan transparan bahwa rute belum menjamin jalur bebas tangga.

![Detail Fasilitas di Peta, Popover Fitur, dan Rute OSRM](docs/screenshots/04-maps-drawer-route.png)

### 4. Katalog Fasilitas Publik & Penyaring 8 Fitur Aksesibilitas
Pengguna dapat mencari fasilitas berdasarkan nama/kota, menyaring kategori dan kota, mengaktifkan filter **Sesuai Preferensi Saya**, serta menggabungkan 8 chip fitur aksesibilitas berikon vektor (`SVGPath`): *Ramp*, *Lift*, *Toilet Aksesibel*, *Guiding Block*, *Braille*, *BISINDO*, *Audio Loop*, dan *Ruang Sela*. Kartu menampilkan jarak dari lokasi acuan, label favorit, dan status verifikasi.

![Katalog Fasilitas Publik](docs/screenshots/05-facility-catalog.png)

### 5. Halaman Detail Fasilitas, Checklist Aksesibilitas & Mini-Map
Menyajikan informasi alamat, kontak, deskripsi, *mini-map* koordinat beserta status akurasi titik lokasi, checklist lengkap seluruh fitur aksesibilitas dengan catatan kondisi per fitur, tombol navigasi langsung ke peta, serta form **Fasilitas Favorit** dengan catatan akses pribadi.

![Halaman Detail Fasilitas dan Checklist Aksesibilitas](docs/screenshots/06-facility-detail.png)

### 6. Fasilitas Favorit & Catatan Akses Pribadi
Khusus akun pengguna (`MEMBER`), halaman ini menyimpan tempat langganan seperti stasiun atau ruang publik lengkap dengan catatan akses pribadi yang dapat diperbarui langsung (*inline*), pencarian cepat, tombol **Rute di Peta**, **Lihat Detail**, dan **Hapus Favorit**.

![Halaman Fasilitas Favorit](docs/screenshots/07-favorites.png)

### 7. Preferensi Aksesibilitas (WCAG 2.1) & Berbagi Lokasi (±100 m)
Memungkinkan pengguna menyesuaikan profil kebutuhan disabilitas (memprioritaskan rekomendasi di Peta dan Katalog), mengatur **Ukuran Teks (100% / 125% / 150%)**, **Mode Kontras Tinggi**, **Kurangi Gerakan**, serta mengelola **Berbagi Lokasi (opsional)** yang mengaburkan koordinat ±100 m, memutar hash ID setiap jam, dan kedaluwarsa otomatis setelah 6 jam tanpa menampilkan nama atau email pribadi.

![Halaman Preferensi Aksesibilitas dan Tampilan](docs/screenshots/08-accessibility-preferences.png)

### 8. Mode Kontras Tinggi & Kartu Profil Pengguna
Mode Kontras Tinggi mempertegas garis tepi komponen dan memakai latar putih bersih untuk keterbacaan maksimal. Kartu profil di pojok kanan atas menampilkan nama, peran akun, email, profil disabilitas, tombol unggah/hapus foto profil, serta pintasan menuju pengaturan preferensi.

![Mode Kontras Tinggi dan Kartu Profil Pengguna](docs/screenshots/09-high-contrast-profile.png)

### 9. Panel Admin: Kelola Fasilitas, Kategori & Fitur (RBAC)
Akun **Admin** memiliki ruang kerja terpisah (`RUANG ADMIN`) tanpa menu favorit maupun preferensi disabilitas pribadi. Panel menyediakan 4 kartu KPI, tabel fasilitas dengan pencarian, filter status publikasi (*Dipublikasikan*, *Draf*, *Diarsipkan*), pengurutan, form ubah data lengkap dengan **Pilih Koordinat pada Peta** dan matriks 8 fitur aksesibilitas, serta tab pengelolaan **Kategori** dan **Fitur Aksesibilitas**.

![Panel Admin Kelola Fasilitas](docs/screenshots/10-admin-facilities.png)

---

## Teknologi & API yang Dipakai

- **Bahasa & UI:** Java 21 LTS, JavaFX 21 (FXML + CSS)
- **Build & Packaging:** Apache Maven (`javafx-maven-plugin` + `maven-shade-plugin`)
- **Peta & Rute:** OpenStreetMap Tile API, Leaflet.js (`JavaFX WebView`), OSRM Routing API, Nominatim Geocoding API
- **Backend & Database:** Supabase Auth (`GoTrue`) & PostgreSQL REST API (`PostgREST` + RPC) via `java.net.http.HttpClient` dengan auto-refresh JWT
- **Testing:** JUnit 5

---

## Struktur Folder Proyek

```text
AksesSetara/
├── pom.xml                        # Konfigurasi Maven, JavaFX 21, & Fat JAR
├── .env.example                   # Contoh konfigurasi SUPABASE_URL & SUPABASE_ANON_KEY
├── Logo.png                       # Aset logo utama
├── PROJECT_ROADMAP.md             # Daftar fase pengerjaan & checklist verifikasi
├── nbactions.xml                  # Integrasi Run/Debug NetBeans
├── database/
│   ├── schema.sql                 # Skema 6 tabel inti PostgreSQL (termasuk user_bookmarks)
│   ├── rls-policies.sql           # Kebijakan RLS per peran/akun & RPC get_public_presence_points
│   └── seed.sql                   # Data awal kategori, 8 fitur, & fasilitas Jakarta Pusat
├── docs/
│   ├── screenshots/               # Tangkapan layar fitur aplikasi untuk README
│   └── ...                        # Laporan arsitektur API
└── src/
    ├── main/
    │   ├── java/com/aksessetara/
    │   │   ├── App.java           # Entry point JavaFX (Sekali Login auto-restore)
    │   │   ├── Launcher.java      # Peluncur non-Application untuk IDE & Standalone JAR
    │   │   ├── api/               # HttpClient Supabase (auto-refresh 401), OSRM, Nominatim, JsonUtil
    │   │   ├── config/            # AppConfig, SupabaseConfig, AppContext (Singleton DI)
    │   │   ├── controller/        # Controller FXML (Auth, Shell, Maps, Katalog, Detail, Favorit, Preferensi, Admin)
    │   │   ├── enums/             # 7 enum domain (Role, Preferensi, Status Akses, Confidence, Akurasi)
    │   │   ├── model/             # 8 model domain OOP (Facility, FacilityBookmark, User, dll.)
    │   │   ├── navigation/        # ViewNavigator (transisi halaman halus)
    │   │   ├── repository/        # 4 Interface, 4 Supabase REST, & 5 Simulasi fallback thread-safe
    │   │   ├── service/           # Auth, Bookmark, Facility, Map, Preference, ProfileAvatar, Session, Display
    │   │   └── util/              # AsyncUiRunner, AuthUiHelper, DistanceCalculator, FeatureIconFactory, ValidationUtil
    │   └── resources/
    │       ├── css/theme.css      # Palet resmi (#00105B, #6061B6, #C9B5E0, #FCF9EC) + High Contrast
    │       ├── fxml/              # 9 layar FXML lengkap
    │       ├── map/leaflet-map.html
    │       └── images/            # Logo & ilustrasi split-screen Auth
    └── test/java/com/aksessetara/ # Unit test JUnit 5 (6 test class)
```

---

## Cara Menjalankan & Memaketkan Aplikasi

Pastikan sudah terpasang **JDK 21** dan **Apache Maven 3.9+**.

1. **Jalankan unit test:**
   ```bash
   mvn clean test
   ```
2. **Jalankan langsung dari source:**
   ```bash
   mvn javafx:run
   ```
3. **Bangun Standalone Fat JAR untuk dibagikan:**
   ```bash
   mvn clean package
   java -jar target/aksessetara-desktop-standalone.jar
   ```
4. *(Opsional)* **Hubungkan ke Supabase Cloud:** Salin `.env.example` menjadi `.env`, isi `SUPABASE_URL` dan `SUPABASE_ANON_KEY`, lalu jalankan SQL di folder `database/` (`schema.sql` -> `rls-policies.sql` -> `seed.sql`). Tanpa `.env`, aplikasi otomatis berjalan dalam **Mode Simulasi Offline** (akun demo Member: `haikalsunda@gmail.com` / `aksessetara123`, Admin: `admin@aksessetara.id` / `admin123`).
