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

2. Buat atau periksa file `.env` di root proyek. Sesuaikan nilainya dengan konfigurasi PostgreSQL:

   ```properties
   DB_URL=jdbc:postgresql://localhost:5433/simbg
   DB_USERNAME=simbg
   DB_PASSWORD=simbg
   ```

3. Jalankan backend:

   ```powershell
   .\gradlew.bat bootRun
   ```

   Backend berjalan di `http://localhost:8080`.

## Note

*   Pastikan *port* 5433 kosong sebelum menjalankan Docker, atau ganti *port* di `.env` dan `docker-compose.yml` jika ada bentrok.
*   Hibernate diatur untuk `ddl-auto: update`, jadi tabel akan terbuat otomatis saat aplikasi jalan pertama kali.

## Seed data

Database kosong otomatis diisi dengan lima dapur dan lima kurir. Data sekolah, jadwal,
pengiriman, dan riwayat tidak dibuat oleh seeder. Data yang sudah ada di database tetap tersedia.

Untuk mengakses pengelolaan dapur, laporan distribusi, dan riwayat audit secara lokal
sebelum otorisasi kelompok tersedia, jalankan backend dengan profil `mbg3-local`.

```powershell
.\gradlew.bat bootRun --args="--spring.profiles.active=mbg3-local"
```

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
| `GET` | `/api/sekolah` | Daftar sekolah; filter opsional `status`, `jenjang`, `dapurId`, dan `q` |
| `GET` | `/api/sekolah/{id}` | Detail sekolah dan riwayat pengiriman |
| `POST` | `/api/sekolah/create` | Tambah sekolah |
| `PUT` | `/api/sekolah/update` | Ubah data sekolah |
| `DELETE` | `/api/sekolah/{id}/nonaktifkan` | Nonaktifkan sekolah |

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

### Pengiriman

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `GET` | `/api/pengiriman` | Daftar pengiriman |
| `GET` | `/api/pengiriman/{id}` | Detail pengiriman beserta riwayat status |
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

## Alur singkat distribusi

1. Buat jadwal berstatus `DRAF`.
2. Tambahkan alokasi secara manual atau gunakan generate alokasi.
3. Finalisasi jadwal setelah seluruh sekolah aktif di dapur tersebut mendapat alokasi.
4. Berangkatkan pengiriman dengan ID kurir dan waktu berangkat. Sistem membuat kode konfirmasi dan batas tiba 240 menit setelah keberangkatan.
5. Sekolah memeriksa kode lalu mengirim konfirmasi penerimaan. Jadwal berubah menjadi `SELESAI` otomatis setelah seluruh pengiriman non-batal mencapai status akhir.

Riwayat status bersifat append-only. Sekolah dan pengiriman tidak dihapus secara permanen.
