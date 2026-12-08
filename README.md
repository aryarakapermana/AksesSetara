# AksesSetara

Aplikasi desktop **JavaFX 21** untuk membantu penyandang disabilitas dan pendamping menemukan fasilitas umum yang ramah akses sekaligus melihat titik keberadaan pengguna disabilitas di sekitar mereka.

---

## Tema & Masalah yang Diangkat

Proyek ini mengangkat tema **SDG 10: Reduced Inequalities (Mengurangi Kesenjangan)**.

Beberapa masalah nyata yang ingin diselesaikan lewat aplikasi ini:
1. **Minimnya informasi aksesibilitas yang jelas** — Pengguna kursi roda, *low vision*, atau tuli/sulit mendengar sering kesulitan memastikan apakah suatu stasiun, rumah sakit, atau taman benar-benar punya *ramp*, *lift*, *toilet aksesibel*, atau *guiding block* sebelum berangkat. Informasi yang belum pasti juga wajib ditandai jujur sebagai `UNKNOWN`.
2. **Hambatan saat masuk ke aplikasi** — Memaksa pengguna mengetik ulang email dan kata sandi setiap kali membuka aplikasi sangat menyulitkan teman-teman *low vision* maupun disabilitas motorik. Karena itu, AksesSetara memakai sistem **Sekali Login** (daftar langsung masuk dan sesi tersimpan di perangkat).
3. **Navigasi lokasi & pantauan kebutuhan pendampingan** — Aplikasi menyiapkan integrasi **API Maps** (OpenStreetMap + Leaflet + OSRM) untuk menampilkan lokasi fasilitas ramah akses serta titik keberadaan pengguna disabilitas yang membutuhkan bantuan secara sukarela.

---

## Teknologi yang Dipakai

- **Bahasa & UI:** Java 21 LTS, JavaFX 21 (FXML + CSS)
- **Build Tool:** Apache Maven
- **Peta & Rute (Fase 3):** OpenStreetMap, Leaflet.js (`WebView`), OSRM Routing, Nominatim Geocoding
- **Backend & Database (Menyusul di Fase 6):** Supabase Auth & PostgreSQL REST API (`java.net.http.HttpClient`)
- **Testing:** JUnit 5

---

## Struktur Folder Saat Ini

```text
AksesSetara/
├── pom.xml                                  # Konfigurasi Maven & dependensi JavaFX 21
├── .env.example                             # Contoh variabel lingkungan Supabase
├── Logo.png                                 # Aset logo utama
├── PROJECT_ROADMAP.md                       # Daftar 7 fase pengerjaan & checklist uji coba
├── AksesSetara_Project_Brief_Antigravity.md # Spesifikasi proyek
├── docs/                                    # Desain arsitektur, rencana fase, & laporan API
└── src/
    ├── main/
    │   ├── java/com/aksessetara/
    │   │   ├── App.java                     # Entry point JavaFX
    │   │   ├── config/                      # Konstanta aplikasi & dependency container
    │   │   ├── controller/                  # Controller FXML
    │   │   ├── enums/                       # Role, status akses, preferensi, & status laporan
    │   │   ├── model/                       # Model domain OOP
    │   │   ├── navigation/                  # Pengatur perpindahan halaman
    │   │   ├── repository/                  # Interface & repository simulasi (Supabase menyusul)
    │   │   ├── service/                     # Logika auth & manajemen sesi sekali login
    │   │   └── util/                        # Validasi input & helper thread UI
    │   └── resources/
    │       ├── css/theme.css                # Palet warna resmi (#00105B, #6061B6, #C9B5E0, #FCF9EC)
    │       ├── fxml/                        # Tampilan UI (welcome, register, login, session-home)
    │       └── images/                      # Ikon & logo aplikasi
    └── test/java/com/aksessetara/           # Unit test JUnit 5
```

> **Catatan:** Folder `database/` (skema 7 tabel PostgreSQL, kebijakan RLS, dan seed data) serta fitur Peta Interaktif, Katalog Fasilitas, dan Ruang Admin akan menyusul secara bertahap mengikuti `PROJECT_ROADMAP.md` (saat ini baru selesai **Fase 1 & Fase 2**).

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

Untuk panduan progres tiap fase, silakan baca [PROJECT_ROADMAP.md](./PROJECT_ROADMAP.md).
