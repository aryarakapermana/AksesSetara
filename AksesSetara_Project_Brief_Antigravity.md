# AksesSetara — Master Project Specification

**Public Facility Accessibility Information System**
Java OOP · JavaFX · Supabase PostgreSQL · Antigravity IDE

> **Output proyek ini adalah APLIKASI DESKTOP JavaFX, bukan website.**
> Jangan membuat React, Next.js, Laravel, atau aplikasi web sebagai pengganti JavaFX.

**Tujuan utama:** aplikasi desktop untuk membantu pengguna memperoleh informasi aksesibilitas fasilitas umum dan melaporkan informasi yang tidak akurat atau kendala akses.

---

## 0. Cara Memakai Dokumen Ini (untuk AI Agent)

1. Baca seluruh dokumen sebelum menulis kode.
2. Kerjakan **satu tahap per satu waktu** sesuai Bagian 11. Jangan membuat semua fitur sekaligus.
3. Kerjakan hanya yang tertulis di dokumen ini. Jangan menambah fitur, tabel, atau library tanpa persetujuan.
4. Jika ada bagian ambigu, berhenti dan tanyakan, jangan berasumsi.
5. Patuhi aturan pada Bagian 12 (Non-negotiable rules).
6. Jangan melanjutkan ke tahap berikutnya jika tahap sebelumnya belum berhasil di-build.

---

## 1. Informasi dan Identitas Proyek

| Komponen | Ketentuan |
|---|---|
| Nama | AksesSetara |
| Jenis aplikasi | Desktop Application |
| Tema | SDG 10 – Reduced Inequalities |
| Bahasa | Java 21 |
| UI Framework | JavaFX 21 |
| UI Structure | FXML |
| Styling | CSS |
| Build Tool | Maven |
| Database | Supabase PostgreSQL |
| Database Integration | Supabase REST API |
| HTTP Client | Java HttpClient |
| IDE | Antigravity |
| Arsitektur | MVC + Layered Architecture |
| Design Pattern | Repository Pattern |

---

## 2. Tujuan dan Ruang Lingkup Aplikasi

AksesSetara memiliki tujuan:

1. Menyediakan informasi aksesibilitas fasilitas umum.
2. Membantu pengguna mencari fasilitas berdasarkan lokasi dan kategori.
3. Memberikan informasi mengenai fasilitas aksesibilitas yang tersedia.
4. Memungkinkan pengguna melaporkan kesalahan atau kekurangan informasi.
5. Memungkinkan admin mengelola fasilitas dan memproses laporan.

**Target pengguna:**

- Pengguna kursi roda.
- Penyandang disabilitas sensorik.
- Lansia.
- Pendamping atau keluarga.
- Pengelola fasilitas umum.

Aplikasi **tidak boleh** mengklaim bahwa fasilitas sudah sepenuhnya aksesibel hanya berdasarkan data yang dimasukkan. Informasi yang belum diketahui harus ditampilkan sebagai `UNKNOWN`.

---

## 3. Desain UI/UX

Gunakan empat warna yang sudah ditentukan. Jangan mengganti atau menambahkan palet utama tanpa persetujuan.

### 3.1 Color Palette

| Nama | HEX | Penggunaan |
|---|---|---|
| Primary / Navy | `#00105B` | Sidebar, heading, primary button |
| Secondary / Indigo | `#6061B6` | Secondary button, active state |
| Accent / Lavender | `#C9B5E0` | Highlight, badge, elemen dekoratif |
| Background / Cream | `#FCF9EC` | Background utama |

Rekomendasi penggunaan:

- Sidebar: `#00105B`
- Active navigation: `#6061B6`
- Background halaman: `#FCF9EC`
- Card: putih atau cream dengan kontras yang baik
- Accent: `#C9B5E0`
- Heading: `#00105B`
- Primary button: `#00105B`
- Hover button: `#6061B6`

Jangan menggunakan lavender (`#C9B5E0`) untuk teks kecil di atas cream jika kontrasnya tidak memadai. Utamakan keterbacaan.

### 3.2 Referensi Visual

Referensi gaya (hanya inspirasi, **bukan** untuk ditiru persis; buat desain orisinal dengan JavaFX, FXML, dan CSS):

- **Admin dashboard:** sidebar gelap, ringkasan statistik, tabel data.
- **Member dashboard:** katalog fasilitas, pencarian, dan informasi aksesibilitas.
- **Facility detail:** informasi fasilitas dan status aksesibilitas.
- **Report management:** daftar laporan, status, dan tindakan admin.

### 3.3 Prinsip Desain

- Desain modern, minimalis, profesional, dan konsisten.
- Gunakan sidebar untuk navigasi utama.
- Gunakan card untuk ringkasan statistik.
- Gunakan tabel untuk pengelolaan data.
- Gunakan dialog atau halaman form untuk tambah dan edit.
- Gunakan ikon dengan label teks.
- Gunakan status badge dengan teks, bukan warna saja.
- Semua tombol harus mempunyai fungsi nyata.
- Semua halaman harus memiliki loading, empty, success, dan error state yang sesuai.
- Layout harus nyaman pada ukuran jendela desktop yang berbeda.
- Prioritaskan aksesibilitas UI: ukuran teks nyaman, kontras cukup, navigasi jelas, dan fokus keyboard terlihat.

---

## 4. Role dan Hak Akses

Aplikasi memiliki dua role utama.

### 4.1 MEMBER

Member **dapat**:

- Registrasi dan login.
- Melihat dashboard member.
- Melihat daftar fasilitas.
- Mencari fasilitas.
- Memfilter fasilitas berdasarkan kategori dan kota.
- Melihat detail fasilitas.
- Melihat informasi aksesibilitas.
- Mengirim laporan.
- Melihat laporan yang pernah dikirim.
- Melihat status laporan miliknya.
- Logout.

Member **tidak boleh**:

- Mengelola kategori.
- Mengelola fitur aksesibilitas.
- Mengelola seluruh fasilitas.
- Mengakses laporan milik pengguna lain.
- Mengubah status laporan menjadi selesai atau ditolak.

### 4.2 ADMIN

Admin **dapat**:

- Login.
- Melihat dashboard admin.
- Mengelola fasilitas.
- Mengelola kategori.
- Mengelola fitur aksesibilitas.
- Melihat seluruh laporan.
- Memproses laporan.
- Mengubah status laporan.
- Menambahkan catatan admin.
- Melihat riwayat perubahan status.
- Logout.

> Keamanan role harus diperiksa di **service** dan di **database melalui RLS**. Jangan hanya menyembunyikan menu atau tombol pada tampilan.

---

## 5. Daftar Halaman Aplikasi

| No. | File FXML | Fungsi |
|---|---|---|
| 1 | `login.fxml` | Login |
| 2 | `register.fxml` | Registrasi (jika menggunakan alur registrasi aplikasi) |
| 3 | `admin-dashboard.fxml` | Dashboard admin |
| 4 | `member-dashboard.fxml` | Dashboard member |
| 5 | `facility-list.fxml` | Katalog fasilitas |
| 6 | `facility-detail.fxml` | Detail fasilitas |
| 7 | `facility-form.fxml` | Tambah dan edit fasilitas |
| 8 | `category-management.fxml` | Kelola kategori |
| 9 | `accessibility-feature-management.fxml` | Kelola fitur aksesibilitas |
| 10 | `report-management.fxml` | Kelola seluruh laporan |
| 11 | `my-reports.fxml` | Laporan milik member |

### 5.1 Login

Komponen:

- Logo atau nama aplikasi.
- Email.
- Password.
- Tombol login.
- Link registrasi apabila registrasi diaktifkan.
- Pesan kesalahan.
- Loading indicator.

Alur:

1. Pengguna memasukkan email dan password.
2. Aplikasi mengirim autentikasi ke Supabase Auth.
3. Jika berhasil, aplikasi mengambil profil pengguna.
4. Aplikasi memeriksa role.
5. ADMIN masuk ke dashboard admin.
6. MEMBER masuk ke dashboard member.

### 5.2 Dashboard Admin

Tampilkan:

- Total fasilitas.
- Fasilitas published.
- Fasilitas pending.
- Total laporan.
- Laporan yang belum ditinjau.
- Laporan terbaru.
- Navigasi pengelolaan data.

Semua statistik harus berasal dari database, bukan angka dummy permanen.

### 5.3 Dashboard Member

Tampilkan:

- Sambutan pengguna.
- Kolom pencarian fasilitas.
- Kategori fasilitas.
- Fasilitas terbaru atau fasilitas yang dipublikasikan.
- Ringkasan laporan milik pengguna.
- Tombol menuju katalog fasilitas.

### 5.4 Katalog Fasilitas

Tampilkan:

- Nama fasilitas.
- Kategori.
- Kota.
- Alamat singkat.
- Tombol detail.
- Search bar.
- Filter kategori.
- Filter kota.

### 5.5 Detail Fasilitas

Tampilkan:

- Nama fasilitas.
- Kategori.
- Alamat.
- Kota.
- Deskripsi.
- Nomor telepon.
- Daftar fitur aksesibilitas.
- Status setiap fitur.
- Catatan setiap fitur.
- Tombol laporkan informasi yang salah.

### 5.6 Form Laporan

Field:

- Fasilitas yang dilaporkan.
- Jenis laporan.
- Deskripsi laporan.

Jenis laporan disimpan pada `report_type`. Pilihan yang ditampilkan dapat berupa kategori laporan yang sederhana dan relevan. **Jangan membuat tabel baru** hanya untuk pilihan ini.

### 5.7 Manajemen Laporan Admin

Tampilkan:

- ID laporan.
- Nama pelapor.
- Nama fasilitas.
- Jenis laporan.
- Deskripsi.
- Status.
- Tanggal laporan.
- Catatan admin.
- Tombol detail atau tinjau.

Admin dapat mengubah status menjadi:

- `IN_REVIEW`
- `RESOLVED`
- `REJECTED`

Setiap perubahan harus masuk ke tabel riwayat (`report_status_history`).

---

## 6. Rancangan Database Supabase

Gunakan **tepat tujuh tabel** berikut sebagai baseline. **Jangan menambahkan tabel baru tanpa persetujuan.**

| No. | Tabel | Fungsi |
|---|---|---|
| 1 | `users` | Profil pengguna dan role |
| 2 | `facility_categories` | Kategori fasilitas |
| 3 | `facilities` | Data fasilitas umum |
| 4 | `accessibility_features` | Daftar fitur aksesibilitas |
| 5 | `facility_accessibility` | Relasi fasilitas dan fitur |
| 6 | `reports` | Laporan dari pengguna |
| 7 | `report_status_history` | Riwayat perubahan status laporan |

### 6.1 Tabel `users`

| Atribut | Keterangan |
|---|---|
| `user_id` | Primary key, UUID dari Supabase Auth |
| `full_name` | Nama lengkap |
| `email` | Email unik |
| `role` | `ADMIN` / `MEMBER` |
| `is_active` | Status akun |
| `created_at` | Waktu pembuatan |

- `user_id` dihubungkan ke `auth.users.id`.
- **Jangan** menyimpan password pada tabel ini.

### 6.2 Tabel `facility_categories`

| Atribut | Keterangan |
|---|---|
| `category_id` | Primary key |
| `category_name` | Nama kategori |
| `description` | Deskripsi |

### 6.3 Tabel `facilities`

| Atribut | Keterangan |
|---|---|
| `facility_id` | Primary key |
| `category_id` | Foreign key kategori |
| `created_by` | Foreign key pengguna |
| `facility_name` | Nama fasilitas |
| `address` | Alamat |
| `city` | Kota |
| `description` | Deskripsi |
| `phone` | Nomor telepon |
| `publication_status` | Status publikasi |
| `created_at` | Waktu pembuatan |
| `updated_at` | Waktu pembaruan |

Status publikasi:

- `PENDING`
- `PUBLISHED`
- `ARCHIVED`

### 6.4 Tabel `accessibility_features`

| Atribut | Keterangan |
|---|---|
| `feature_id` | Primary key |
| `feature_code` | Kode fitur unik |
| `feature_name` | Nama fitur |
| `description` | Deskripsi |

Contoh data awal (seed), **bukan** atribut baru:

- Ramp
- Elevator
- Accessible toilet
- Braille signage
- Tactile paving
- Accessible parking

### 6.5 Tabel `facility_accessibility`

| Atribut | Keterangan |
|---|---|
| `facility_id` | Foreign key fasilitas |
| `feature_id` | Foreign key fitur |
| `availability` | Status ketersediaan |
| `notes` | Catatan |

Primary key gabungan: `(facility_id, feature_id)`

Status ketersediaan:

- `AVAILABLE`
- `UNAVAILABLE`
- `UNKNOWN`

### 6.6 Tabel `reports`

| Atribut | Keterangan |
|---|---|
| `report_id` | Primary key |
| `user_id` | Foreign key pelapor |
| `facility_id` | Foreign key fasilitas |
| `report_type` | Jenis laporan |
| `description` | Isi laporan |
| `status` | Status laporan |
| `admin_note` | Catatan admin |
| `reviewed_by` | Foreign key admin, nullable |
| `created_at` | Waktu pembuatan |
| `updated_at` | Waktu pembaruan |

Status laporan:

- `SUBMITTED`
- `IN_REVIEW`
- `RESOLVED`
- `REJECTED`

### 6.7 Tabel `report_status_history`

| Atribut | Keterangan |
|---|---|
| `history_id` | Primary key |
| `report_id` | Foreign key laporan |
| `changed_by` | Foreign key pengguna |
| `old_status` | Status sebelumnya |
| `new_status` | Status baru |
| `note` | Catatan perubahan |
| `changed_at` | Waktu perubahan |

---

## 7. Relasi ERD

Relasi yang harus dibuat:

```
users
  |
  | 1:N
  v
facilities
  |
  | N:1
  v
facility_categories

facilities
  |
  | 1:N
  v
facility_accessibility
  |
  | N:1
  v
accessibility_features

users
  |
  | 1:N
  v
reports
  |
  | N:1
  v
facilities

reports
  |
  | 1:N
  v
report_status_history
```

Catatan:

- `users` memiliki relasi ke `facilities.created_by`.
- `users` memiliki relasi ke `reports.user_id`.
- `users` memiliki relasi ke `reports.reviewed_by`.
- `users` memiliki relasi ke `report_status_history.changed_by`.
- `facility_accessibility` adalah tabel penghubung many-to-many.

---

## 8. Arsitektur Java

Gunakan arsitektur berikut:

```
FXML + CSS
    |
    v
Controller
    |
    v
Service
    |
    v
Repository Interface
    |
    v
Supabase Repository
    |
    v
Java HttpClient
    |
    v
Supabase REST API
    |
    v
PostgreSQL
```

### 8.1 Model

- `User`
- `FacilityCategory`
- `Facility`
- `AccessibilityFeature`
- `FacilityAccessibility`
- `Report`
- `ReportStatusHistory`

### 8.2 Enum

- `UserRole`
- `PublicationStatus`
- `AvailabilityStatus`
- `ReportStatus`

### 8.3 Repository Interface

Buat interface sesuai kebutuhan, misalnya:

- `UserRepository`
- `FacilityRepository`
- `FacilityCategoryRepository`
- `AccessibilityFeatureRepository`
- `FacilityAccessibilityRepository`
- `ReportRepository`
- `ReportStatusHistoryRepository`

### 8.4 Service

- `AuthService`
- `FacilityService`
- `CategoryService`
- `AccessibilityFeatureService`
- `ReportService`
- `DashboardService`

### 8.5 API

- `SupabaseConfig`
- `SupabaseClient`
- `AuthApiClient`
- `JsonUtil`
- `ApiException`

Gunakan `java.net.http.HttpClient`.

Request jaringan harus berjalan **asynchronous atau di background thread** supaya UI tidak freeze.

---

## 9. Struktur Folder Proyek

Buat struktur berikut:

```
AksesSetara/
│
├── pom.xml
├── README.md
├── .gitignore
├── .env.example
│
├── database/
│   ├── schema.sql
│   ├── rls-policies.sql
│   └── seed.sql
│
├── docs/
│   ├── architecture.md
│   └── database-design.md
│
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/
    │   │       └── aksessetara/
    │   │           ├── App.java
    │   │           ├── config/
    │   │           ├── model/
    │   │           ├── enums/
    │   │           ├── controller/
    │   │           ├── service/
    │   │           ├── repository/
    │   │           │   ├── interfaces/
    │   │           │   └── supabase/
    │   │           ├── api/
    │   │           ├── navigation/
    │   │           └── util/
    │   │
    │   └── resources/
    │       ├── fxml/
    │       ├── css/
    │       │   └── theme.css
    │       └── images/
    │
    └── test/
        └── java/
            └── com/
                └── aksessetara/
```

Jangan menggunakan spasi pada nama package Java.

---

## 10. Keamanan Supabase

Bagian ini **sangat penting**.

1. Gunakan Supabase Auth.
2. Gunakan UUID Supabase Auth untuk `users.user_id`.
3. Aktifkan RLS pada tabel yang diakses melalui API.
4. Member hanya dapat melihat laporan miliknya.
5. Member tidak boleh mengubah status laporan admin.
6. Admin dapat mengelola fasilitas dan laporan sesuai kebijakan.
7. Member tidak dapat menaikkan role dirinya menjadi ADMIN.
8. Jangan menaruh **service role key** di aplikasi desktop.
9. Jangan menaruh **database password** di aplikasi desktop.
10. Jangan mencetak access token atau secret pada log.

**Catatan penting untuk Agent:** Supabase `anon`/publishable key bukan mekanisme autentikasi pengguna. Gunakan access token Supabase Auth untuk request yang membutuhkan identitas pengguna, dan pastikan RLS menggunakan identitas tersebut.

Pembuatan akun ADMIN harus dilakukan melalui proses tepercaya, bukan melalui pilihan role yang dapat dimanipulasi pengguna saat registrasi.

Perubahan status laporan dan pencatatan history harus **atomik**, misalnya melalui PostgreSQL function/RPC yang memeriksa izin admin.

---

## 11. Tahapan Pengerjaan di Antigravity

Jangan meminta Agent membuat semua fitur dalam satu kali eksekusi.

### Development Roadmap

| Tahap | Nama | Isi | Target |
|---|---|---|---|
| 1 | Project Setup | Maven, Java 21, JavaFX 21, FXML, CSS, aplikasi pertama | Aplikasi terbuka |
| 2 | Database | Tujuh tabel, relasi, constraint, index, RLS, seed data | Database siap |
| 3 | Supabase Integration | HTTP client, konfigurasi, JSON handling, uji koneksi | Data terbaca |
| 4 | OOP Architecture | Model, enum, repository, service | Struktur kode rapi |
| 5 | Authentication | Login, logout, profil, role, RLS | Akses aman |
| 6 | Core Features | Katalog, detail fasilitas, pengelolaan data, laporan, dashboard | Fitur utama berjalan |
| 7 | Testing and Packaging | Pengujian, dokumentasi, perbaikan UI, packaging aplikasi | Siap demonstrasi |

### 11.1 Prompt untuk Setiap Tahap

#### Tahap 1 — Setup

```
Baca spesifikasi proyek AksesSetara.

Kerjakan Tahap 1 saja.

Buat Maven project Java 21 dengan JavaFX 21.
Buat class App.java, satu halaman FXML,
dan theme.css menggunakan color palette:
#00105B, #6061B6, #C9B5E0, #FCF9EC.

Pastikan aplikasi dapat dijalankan.

Jangan membuat fitur database, login,
atau halaman lainnya terlebih dahulu.

Setelah selesai:
1. Tampilkan struktur folder.
2. Jelaskan file yang dibuat.
3. Jalankan build.
4. Perbaiki semua error.
5. Berikan perintah untuk menjalankan aplikasi.
```

#### Tahap 2 — Database

```
Kerjakan Tahap 2 AksesSetara.

Buat SQL PostgreSQL untuk tujuh tabel
sesuai spesifikasi proyek.

Pastikan:
- Primary key benar.
- Foreign key benar.
- Tipe data konsisten.
- Constraint status benar.
- Unique constraint benar.
- Index sesuai kebutuhan.
- RLS dirancang dengan benar.

Buat file:
database/schema.sql
database/rls-policies.sql
database/seed.sql

Jangan mengganti Supabase dengan MySQL.
Jangan menambahkan entitas baru tanpa persetujuan.

Periksa ulang seluruh relasi sebelum selesai.
```

#### Tahap 3 — Supabase Integration

```
Kerjakan Tahap 3.

Buat integrasi Supabase REST API
menggunakan Java HttpClient.

Buat:
- SupabaseConfig
- SupabaseClient
- JSON helper
- Error handling
- Timeout handling

Gunakan HTTPS.
Jangan gunakan JDBC.
Jangan menaruh service_role key
atau database password di aplikasi.

Lakukan pengujian membaca data fasilitas.
Jangan membuat fitur UI tambahan dahulu.
```

#### Tahap 4 — OOP

```
Kerjakan Tahap 4.

Buat seluruh model, enum, repository interface,
implementasi Supabase repository, dan service
sesuai rancangan proyek.

Terapkan:
- Encapsulation
- Abstraction
- Inheritance jika memang relevan
- Polymorphism
- Repository Pattern
- Layered Architecture

Jangan membuat semua logika di controller.
Pastikan kode dapat dikompilasi.
```

#### Tahap 5 — Authentication

```
Kerjakan Tahap 5.

Integrasikan Supabase Auth.

Buat:
- Login
- Logout
- Pengambilan profil
- Pemeriksaan role
- Session handling

Gunakan access token Supabase Auth
untuk request pengguna yang terautentikasi.

Pastikan role tidak dapat dimanipulasi
dari UI atau request pengguna biasa.

Uji RLS untuk MEMBER dan ADMIN.
```

#### Tahap 6 — Fitur Utama

```
Kerjakan Tahap 6.

Implementasikan fitur sesuai spesifikasi:

1. Dashboard admin.
2. Dashboard member.
3. Katalog fasilitas.
4. Search dan filter.
5. Detail fasilitas.
6. Informasi aksesibilitas.
7. CRUD fasilitas.
8. Manajemen kategori.
9. Manajemen fitur aksesibilitas.
10. Form laporan.
11. Daftar laporan member.
12. Manajemen laporan admin.
13. Riwayat status laporan.

Pastikan seluruh data berasal dari Supabase.
Jangan menggunakan dummy data sebagai hasil akhir.
Jangan menambah tabel tanpa persetujuan.
```

#### Tahap 7 — Testing dan Finalisasi

```
Kerjakan Tahap 7.

Lakukan:
- Build verification.
- Unit testing.
- Pengujian alur MEMBER.
- Pengujian alur ADMIN.
- Pengujian RLS.
- Pengujian error jaringan.
- Pengujian validasi form.
- Pemeriksaan keamanan konfigurasi.
- Pemeriksaan konsistensi UI.

Perbaiki semua error yang ditemukan.
Buat README lengkap.
Siapkan packaging desktop jika memungkinkan.

Jangan menyatakan proyek selesai
jika masih terdapat error build atau
fitur utama yang belum berfungsi.
```

---

## 12. Aturan Penting untuk AI Agent (Non-negotiable Rules)

**Wajib dipatuhi:**

1. Jangan mengganti JavaFX menjadi framework web.
2. Jangan mengganti Supabase menjadi MySQL.
3. Jangan menggunakan JDBC untuk koneksi database desktop.
4. Jangan menambahkan entitas atau tabel baru tanpa persetujuan.
5. Jangan mengubah nama dan atribut tujuh tabel tanpa alasan dan persetujuan.
6. Jangan menyimpan password plaintext.
7. Jangan menaruh service role key di aplikasi.
8. Jangan menaruh seluruh kode dalam satu class.
9. Jangan membuat UI yang tombolnya tidak berfungsi.
10. Jangan menggunakan data dummy sebagai data permanen.
11. Jangan melanjutkan tahap jika tahap sebelumnya belum berhasil dibangun.
12. Jangan menghapus file yang sudah dibuat tanpa memeriksa dampaknya.
13. Jangan mengubah color palette yang telah ditentukan.
14. Jangan mengklaim fitur berhasil sebelum melakukan pengujian.

---

## 13. Kriteria Keberhasilan Proyek

Proyek dianggap berhasil apabila:

- [ ] Aplikasi JavaFX dapat dijalankan.
- [ ] UI menggunakan empat warna yang ditentukan.
- [ ] Login Supabase Auth berfungsi.
- [ ] Role MEMBER dan ADMIN berfungsi.
- [ ] Data fasilitas berasal dari Supabase.
- [ ] Search dan filter bekerja.
- [ ] Detail aksesibilitas dapat dilihat.
- [ ] Member dapat mengirim laporan.
- [ ] Member hanya dapat melihat laporan miliknya.
- [ ] Admin dapat mengelola fasilitas.
- [ ] Admin dapat meninjau laporan.
- [ ] Riwayat perubahan status tersimpan.
- [ ] RLS diuji.
- [ ] Tidak ada secret yang tertanam di aplikasi.
- [ ] Build dan pengujian utama berhasil.
- [ ] Dokumentasi instalasi tersedia.

---

## 14. Rekomendasi Pembagian Kerja (Jika Memakai Beberapa Agent)

- **Agent 1 — Backend & Database:** Supabase, SQL, RLS, REST API, model, repository, dan service.
- **Agent 2 — UI/UX:** JavaFX, FXML, CSS, navigasi, dashboard, dan komponen tampilan.
- **Agent 3 — Integrasi & Testing:** menghubungkan UI dengan backend, menguji fitur, dan memperbaiki bug.

Pastikan ketiganya memakai spesifikasi dan nama model yang sama agar hasilnya tidak bertabrakan.
