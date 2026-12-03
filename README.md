# SIMBG MBG3 — Backend

Backend REST API untuk Modul MBG3 (Distribusi Porsi), yang mengelola jadwal distribusi dari dapur ke sekolah, alokasi pengiriman, kurir, konfirmasi penerimaan, dan riwayat status.

## Teknologi

- Java 25
- Spring Boot 4.1.2, Spring Web MVC, Spring Data JPA, Hibernate
- PostgreSQL 16
- Gradle Wrapper
- Docker Compose

## Menjalankan aplikasi


1. Jalankan PostgreSQL:

   ```powershell
   docker compose up -d
   ```

2. Salin `.env.example` menjadi `.env`. Isi `JWT_SECRET` dan `API_KEY` dengan nilai bersama kelompok. Sesuaikan koneksi PostgreSQL:

   ```properties
   DB_URL=jdbc:postgresql://localhost:5433/mbg3_db
   DB_USERNAME=simbg
   DB_PASSWORD=simbg
   ```

3. Jalankan backend:

   ```powershell
   .\gradlew bootRun
   ```

   Backend berjalan di `http://localhost:8083`.

## Note

*   Pastikan *port* 5433 kosong sebelum menjalankan Docker, atau ganti *port* di `.env` dan `docker-compose.yml` jika ada bentrok.
*   Hibernate diatur untuk `ddl-auto: update`, jadi tabel akan terbuat otomatis saat aplikasi jalan pertama kali.

## Seed data

Database kosong otomatis diisi dengan lima dapur dan lima kurir. Identitas sekolah berasal dari MBG2.
Untuk basis data demo baru, `SEED_KONFIGURASI_SEKOLAH=true` mengisi dapur dan kebutuhan porsi bagi sekolah aktif saat
sinkronisasi penuh pertama. Konfigurasi yang sudah diisi pengguna dipertahankan.

## Integrasi Profile, MBG1, MBG2, dan MBG4

- Jalankan service Profile di port 8080. Set `JWT_SECRET` minimal 32 byte dengan nilai yang sama pada Profile dan MBG3.
- Frontend masuk melalui Profile. Semua rute publik `/api/**` MBG3 memerlukan `Authorization: Bearer <token>`. MBG3 memvalidasi tanda tangan HS256 dan masa berlaku token secara lokal.
- Set `MBG2_BASE_URL` ke alamat MBG2 dan `API_KEY` ke key internal bersama. Sinkronisasi sekolah berjalan saat startup dan berkala. Admin juga bisa memicunya melalui `POST /api/sekolah/sinkron`. MBG2 dapat mengirim perubahan sekolah setelah transaksi commit melalui `POST /api/internal/sync/sekolah`.
- Set `MBG1_BASE_URL` ke alamat MBG1 untuk validasi Menu Siklus. MBG3 mencari menu `DISETUJUI` melalui `GET /api/internal/menu-siklus` dengan `dapurId`, `tanggal`, `status=DISETUJUI`, dan `sekolahId` untuk pencarian per sekolah. Jika pencarian tanpa `sekolahId` ditolak HTTP 400, MBG3 mencari pada sekolah aktif yang dipetakan ke dapur. Untuk pencarian per sekolah, MBG1 mengembalikan menu yang sesuai dengan sekolah tersebut. Sertakan `jenjang` (`SD`, `SMP`, atau `SMA_SMK`) agar MBG3 juga dapat memeriksa kelompok sasaran secara eksplisit.
- Aturan menu mengikuti acceptance criteria PBI-BE-DIS21 dan PBI-BE-DIS25 pada backlog A02. Jadwal baru dan Salin Jadwal memerlukan menu yang disetujui di dapur dan tanggal tujuan. Tambah Alokasi dan Generate Alokasi mengisi `menuSiklusId`. Jika satu sekolah tidak punya menu yang sesuai, Generate Alokasi ditolak seluruhnya. Salin Jadwal mencatat sekolah tersebut dalam `dilewati`. Finalisasi memeriksa ulang menu. Semua operasi ini mengembalikan HTTP 503 tanpa menyimpan perubahan saat MBG1 tidak tersedia. PDF V2 mendeskripsikan perilaku berbeda untuk alokasi saat menu atau MBG1 tidak tersedia.
- Rekap penerima aktif diambil dari MBG2 sebagai acuan. Pengguna tetap bisa mengisi kebutuhan porsi manual. Sinkronisasi yang bertabrakan menerima HTTP 409. Status sekolah `NONAKTIF` membatalkan alokasi `DIJADWALKAN` pada jadwal `DRAF` dalam transaksi sinkronisasi.
- Akun `OPERATOR_SEKOLAH` harus ditugaskan ke sekolah di MBG2. MBG3 mencocokkan `sub` dari JWT Profile dengan `operatorSekolahId` hasil sinkronisasi MBG2. Akun yang menangani beberapa sekolah dapat melihat pengiriman dari semua sekolah yang ditugaskan kepadanya.
- ID riwayat status pengiriman yang baru berformat `RPGxxxx`. Prefix `RSPxxxx` digunakan untuk Resep di MBG1. Audit MBG3 menampilkan ID asli untuk riwayat yang sudah tersimpan.
- Rute `/api/internal/**` menggunakan header `X-API-KEY`. Rute `POST /api/internal/sync/sekolah` menerima satu objek sekolah dengan format yang sama seperti entri dari `GET /api/internal/sekolah` di MBG2.

## Tes dan coverage

```powershell
.\gradlew.bat jacocoTestReport
```

## Monitoring MBG3 di server deployment

Prometheus mengambil metrik Spring Boot dari `backend:9091`. Grafana menyediakan dashboard
**MBG3 Distribusi Porsi** untuk status scrape, request per detik, latensi p95, respons 4xx/5xx,
heap JVM, dan CPU proses Java. Port metrik dan Prometheus hanya digunakan di jaringan Compose.
Grafana tersedia sebagai viewer di loopback server melalui SSH. Overlay ini memakai jaringan
default Compose. Jika layanan `backend` memakai jaringan khusus, hubungkan Prometheus ke
jaringan yang sama agar nama `backend` dapat diakses.

1. Publikasikan image MBG3 yang memuat profil `monitoring` melalui pipeline. Salin
   `compose.monitoring.yml` dan direktori `monitoring/` ke `~/simbg3-deploy` di server.
2. Di direktori tersebut, tambahkan `COMPOSE_FILE=docker-compose.yml:compose.monitoring.yml`
   ke `.env` Compose. Gunakan nama file Compose utama yang sebenarnya jika berbeda.
   Pengaturan ini juga dibaca oleh skrip deploy ketika memanggil `docker compose`.
3. Jalankan dari server:

   ```sh
   cd ~/simbg3-deploy
   docker compose config --services
   docker compose up -d backend prometheus grafana
   ```

4. Buka tunnel dari komputer lokal dengan
   `ssh -N -L 127.0.0.1:13003:127.0.0.1:13003 ubuntu@HOST_MBG3`.
   Buka `http://127.0.0.1:13003/d/mbg3-overview`. Jika port server diubah melalui
   `MBG3_GRAFANA_PORT`, sesuaikan port tujuan tunnel.
5. Pastikan panel **Status scrape MBG3** bernilai `1`. Gunakan aplikasi untuk membuka jadwal
   dan pengiriman, lalu tunggu beberapa scrape. Panel HTTP menampilkan data setelah ada
   request API. Simpan tangkapan layar dashboard beserta waktu dan skenario kinerja yang dijalankan
   sebagai bukti monitoring deployment.

## Format respons

Respons API dibungkus dalam format berikut:

```json
{
  "status": 200,
  "message": "Success",
  "timestamp": "2026-10-23T10:00:00+07:00",
  "data": {}
}
```

Jika terjadi kesalahan, `data` bernilai `null` dan `message` berisi keterangan kesalahan.

## Daftar endpoint

### Beranda dan referensi

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `GET` | `/api/home` | Ringkasan dashboard distribusi |
| `GET` | `/api/dapur` | Daftar dapur |
| `GET` | `/api/kurir` | Daftar kurir |
| `GET` | `/api/internal/dapur` | Daftar dapur dengan header `X-API-KEY`; filter opsional `updatedSince` (ISO-8601 dengan offset) |
| `GET` | `/api/internal/dapur/{id}` | Detail dapur dengan header `X-API-KEY` |

### Sekolah

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `GET` | `/api/sekolah` | Daftar sekolah dengan filter opsional `status`, `jenjang`, `dapurId`, `q`, dan `penugasan` (`SUDAH_DITUGASKAN` atau `BELUM_DITUGASKAN`) |
| `GET` | `/api/sekolah/{id}` | Detail sekolah, riwayat pengiriman, dan acuan penerima aktif. Jika MBG2 tidak tersedia, detail tetap HTTP 200 dengan `penerimaAktifTersedia: false` |
| `GET` | `/api/sekolah/{id}/rekap-penerima` | Jumlah penerima aktif dari MBG2 dalam cakupan pengguna |
| `GET` | `/api/internal/sekolah/{id}/pengiriman-aktif` | `jumlahAktif`, `adaDijadwalkan`, dan `adaDalamPerjalanan` (API key) |
| `POST` | `/api/sekolah/sinkron` | Tarik ulang replika sekolah dari MBG2 (Admin) |
| `PUT` | `/api/sekolah/update` | Ubah data sekolah |
| `POST` | `/api/internal/sync/sekolah` | Perbarui satu sekolah dari MBG2 (API key) |
| `GET` | `/api/internal/pemetaan-sekolah` | Pemetaan sekolah yang sudah ditugaskan, dengan filter opsional `dapurId` dan `sekolahId` (API key) |

### Jadwal distribusi

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `GET` | `/api/jadwal` | Daftar jadwal; filter opsional `status` dan `tanggal` (`YYYY-MM-DD`) |
| `GET` | `/api/jadwal/{id}` | Detail jadwal beserta alokasi |
| `POST` | `/api/jadwal/create` | Buat jadwal berstatus Draf |
| `PUT` | `/api/jadwal/update` | Ubah total porsi pada jadwal Draf |
| `PUT` | `/api/jadwal/{id}/finalisasi` | Finalisasi jadwal |
| `PUT` | `/api/jadwal/batalkan` | Batalkan jadwal dan alokasi yang belum berangkat |
| `POST` | `/api/jadwal/{id}/generate-alokasi` | Buat alokasi otomatis untuk sekolah aktif yang belum dialokasikan |
| `POST` | `/api/jadwal/{id}/salin` | Salin jadwal menjadi Draf di dapur yang sama. Kirim `tanggalDistribusi` dalam format `YYYY-MM-DD` |
| `GET` | `/api/jadwal/{id}/berita-acara` | Ringkasan jadwal Selesai beserta pengiriman dan total porsi |

### Pengiriman

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `GET` | `/api/pengiriman` | Daftar pengiriman |
| `GET` | `/api/pengiriman/{id}` | Detail pengiriman beserta riwayat status |
| `GET` | `/api/internal/pengiriman?sekolahId=` | Daftar pengiriman untuk satu sekolah (API key) |
| `GET` | `/api/internal/pengiriman/{id}` | Detail pengiriman untuk integrasi antarservice (API key) |
| `GET` | `/api/pengiriman/antrian-konfirmasi` | Pengiriman dalam perjalanan yang menunggu konfirmasi |
| `POST` | `/api/pengiriman/create` | Tambah alokasi pengiriman |
| `PUT` | `/api/pengiriman/update` | Ubah jumlah porsi alokasi |
| `DELETE` | `/api/pengiriman/{id}/batalkan` | Batalkan alokasi yang belum berangkat |
| `PUT` | `/api/pengiriman/berangkat` | Berangkatkan pengiriman dan buat kode konfirmasi |
| `PUT` | `/api/pengiriman/gagal` | Tandai pengiriman dalam perjalanan sebagai gagal |
| `GET` | `/api/pengiriman/statistik?period=BULANAN&year=2026` | Statistik bulanan atau kuartalan berdasarkan tanggal distribusi |

Parameter `period` untuk statistik menerima `BULANAN` atau `KUARTAL`; `year` wajib diisi.

### Konfirmasi penerimaan

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `POST` | `/api/konfirmasi/cek` | Validasi ID pengiriman dan kode konfirmasi, lalu tampilkan ringkasan |
| `PUT` | `/api/konfirmasi` | Simpan konfirmasi penerimaan |

### Laporan dan audit

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `GET` | `/api/laporan/realisasi` | Total dan rincian realisasi per sekolah. Filter opsional `dari`, `sampai`, `dapurId`, dan `sekolahId` |
| `GET` | `/api/riwayat` | Audit perubahan status terbaru lebih dulu. Filter `pengirimanId`, `statusBaru`, `dilakukanOleh`, `sumber`, `dari`, dan `sampai`. Gunakan `page` dan `size` untuk paginasi |

## Alur singkat distribusi

1. Buat jadwal berstatus `DRAF`.
2. Tambahkan alokasi secara manual atau gunakan generate alokasi.
3. Finalisasi jadwal setelah seluruh sekolah aktif di dapur tersebut yang sudah memiliki kebutuhan porsi mendapat alokasi.
4. Berangkatkan pengiriman dengan ID kurir dan waktu berangkat. Sistem membuat kode konfirmasi dan batas tiba 240 menit setelah keberangkatan.
5. Sekolah memeriksa kode lalu mengirim konfirmasi penerimaan. Jadwal berubah menjadi `SELESAI` otomatis setelah seluruh pengiriman non-batal mencapai status akhir.

## Kontrak notifikasi perubahan Dapur untuk MBG4

Set `MBG4_BASE_URL`, misalnya `http://localhost:8084`, untuk mengirim notifikasi setelah transaksi tambah,
ubah, atau nonaktifkan Dapur berhasil commit. Mode bawaan `MBG4_DAPUR_SYNC_MODE=push` memakai
`POST /api/internal/sync/dapur` dengan `X-API-KEY` dan satu objek Dapur sebagai body.

Untuk MBG4 yang menyediakan `POST /api/dapur/sinkron`, set `MBG4_DAPUR_SYNC_MODE=pull` di MBG3.
MBG3 meneruskan JWT Profile milik ADMIN yang melakukan perubahan ke endpoint sinkronisasi tersebut.
Atur konfigurasi runtime MBG4 berikut, dengan JWT secret dan key internal yang sama seperti MBG3.

```properties
AUTH_MODE=profile
REFERENCE_SYNC_MODE=http
SIMBG3_BASE_URL=http://localhost:8083/api/internal/compat/mbg4
```

MBG4 mengambil Dapur dengan `X-API-KEY`. Rute kompatibilitas mengembalikan array langsung dengan waktu
lokal WIB sesuai tipe MBG4. Rute standar `GET /api/internal/dapur` tetap mengembalikan base response.
Jika MBG4 gagal menerima notifikasi, transaksi di MBG3 tetap berhasil dan kegagalan dicatat di log.

```json
{
  "id": "DPR0001",
  "namaDapur": "SPPG Beji",
  "alamat": "Jalan Beji",
  "wilayah": "Depok",
  "kapasitasProduksiHarian": 1000,
  "namaPenanggungJawab": "Siti Aminah",
  "telepon": "021123456",
  "status": "AKTIF",
  "createdAt": "2026-11-20T09:00:00+07:00",
  "updatedAt": "2026-11-27T10:00:00+07:00"
}
```

MBG4 memvalidasi API key, melakukan upsert berdasarkan `id`, dan mengabaikan salinan yang sama atau lebih lama berdasarkan `updatedAt` dari MBG3. MBG4 dapat mengembalikan HTTP 200 atau 204. Jika notifikasi gagal, MBG3 mencatatnya di log dan MBG4 dapat mengambil perubahan melalui endpoint Dapur saat sinkronisasi berkala.

Riwayat status bersifat append-only. Sekolah dan pengiriman tidak dihapus secara permanen.
