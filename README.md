# SIMBG MBG3 - Backend

REST API untuk distribusi porsi dari dapur ke sekolah. MBG3 menangani jadwal,
alokasi porsi, pengiriman oleh kurir, konfirmasi penerimaan, dan riwayat status.

## Teknologi

- Java 25
- Spring Boot 4.1.2, Spring Web MVC, Spring Data JPA, Hibernate
- PostgreSQL 16
- Gradle Wrapper
- Docker Compose

## Menjalankan aplikasi

1. Jalankan PostgreSQL.

   ```powershell
   docker compose up -d
   ```

2. Salin `.env.example` ke `.env`, lalu isi `JWT_SECRET` dan `API_KEY` dengan nilai
   yang dipakai tim. Gunakan koneksi di bawah untuk PostgreSQL lokal.

   ```properties
   DB_URL=jdbc:postgresql://localhost:5433/mbg3_db
   DB_USERNAME=simbg
   DB_PASSWORD=simbg
   ```

3. Jalankan backend.

   ```powershell
   .\gradlew bootRun
   ```

   Backend berjalan di `http://localhost:8083`.

Jika port 5433 sudah dipakai, ganti port di `docker-compose.yaml` dan
sesuaikan `DB_URL` di `.env`. Hibernate membuat dan memperbarui tabel dengan
`ddl-auto: update`.

## Seed data

Database baru diisi dengan lima dapur dan lima kurir. Data sekolah diambil
dari MBG2. Untuk demo, `SEED_KONFIGURASI_SEKOLAH=true` mengisi dapur dan
kebutuhan porsi sekolah aktif saat sinkronisasi penuh pertama. Setelan yang
sudah diisi pengguna tetap dipakai.

## Integrasi Profile, MBG1, MBG2, dan MBG4

- Jalankan Profile di port 8080. Frontend login lewat Profile lalu mengirim
  `Authorization: Bearer <token>` ke rute publik `/api/**` MBG3. MBG3
  memeriksa tanda tangan HS256 dan masa berlaku token secara lokal. Gunakan
  `JWT_SECRET` yang sama di Profile dan MBG3, minimal 32 byte.
- Set `MBG2_BASE_URL` ke alamat MBG2 dan `API_KEY` ke key bersama tim. MBG3
  menarik data sekolah saat startup dan secara berkala. Admin bisa memicu
  sinkronisasi lewat `POST /api/sekolah/sinkron`. Setelah transaksi commit,
  MBG2 juga bisa mengirim satu objek sekolah ke `POST /api/internal/sync/sekolah`
  dengan format entri dari `GET /api/internal/sekolah`. Semua rute
  `/api/internal/**` memakai header `X-API-KEY`.
- Set `MBG1_BASE_URL` ke alamat MBG1. MBG3 mencari menu lewat
  `GET /api/internal/menu-siklus` dengan `dapurId`, `tanggal`, dan
  `status=DISETUJUI`. Untuk pencarian per sekolah, MBG3 menyertakan
  `sekolahId`. Jika MBG1 menolak pencarian tanpa `sekolahId` dengan HTTP 400,
  MBG3 mencari menu per sekolah aktif di dapur tersebut. Sertakan `jenjang`
  (`SD`, `SMP`, atau `SMA_SMK`) di respons MBG1 untuk pemeriksaan kelompok sasaran.
- Validasi menu mengikuti PBI-BE-DIS21 dan PBI-BE-DIS25 pada backlog A02.
  Buat dan Salin Jadwal memerlukan menu disetujui di dapur dan tanggal tujuan.
  Tambah dan Generate Alokasi mengisi `menuSiklusId`. Jika satu sekolah tidak
  punya menu yang cocok, Generate Alokasi gagal seluruhnya. Salin Jadwal
  memasukkan sekolah tersebut ke `dilewati`, dan Finalisasi mengecek ulang menu.
  Jika MBG1 tidak tersedia, operasi tersebut mengembalikan HTTP 503 dan tidak
  menyimpan perubahan. PDF V2 memuat aturan alokasi yang berbeda untuk kedua kasus.
- Rekap penerima aktif dari MBG2 dipakai sebagai acuan kebutuhan porsi.
  Pengguna bisa mengisi kebutuhan porsi sendiri. Sinkronisasi yang bertabrakan
  mendapat HTTP 409. Jika sekolah menjadi `NONAKTIF`, transaksi sinkronisasi
  juga membatalkan alokasi `DIJADWALKAN` pada jadwal `DRAF`.
- Penugasan akun `OPERATOR_SEKOLAH` diatur di MBG2. MBG3 mencocokkan
  klaim `sub` dengan `operatorSekolahId` hasil sinkronisasi. Operator bisa melihat
  pengiriman dari semua sekolah yang ditugaskan kepadanya.
- Riwayat status pengiriman baru memakai ID `RPGxxxx`. MBG1 memakai
  `RSPxxxx` untuk Resep. Audit MBG3 tetap menampilkan ID lama yang sudah tersimpan.

## Tes dan coverage

Backend MBG3 diuji dengan JUnit 5, Mockito, dan Spring MockMvc. Hasilnya
**104 tes lulus**, dengan **99,87% line coverage** dan **83,56% branch coverage**
di JaCoCo.

```powershell
.\gradlew.bat jacocoTestReport jacocoTestCoverageVerification
```

Buka `build/reports/tests/test/index.html` untuk hasil tes dan
`build/reports/jacoco/test/html/index.html` untuk coverage. CI mensyaratkan
line coverage backend minimal 80%.

### Unit testing

| Tes | Skenario |
| --- | --- |
| [PorsiDistribusiTest](src/test/java/apap/ti/_6/simbg_2406426012_be/service/PorsiDistribusiTest.java) | Menghitung porsi dikirim, diterima, dan terbuang untuk berbagai status akhir. Mencakup daftar kosong dan pengiriman lama tanpa angka penerimaan. |
| [DapurRequestDTOTest](src/test/java/apap/ti/_6/simbg_2406426012_be/dto/request/DapurRequestDTOTest.java) | Menolak nama dapur kosong dan menguji batas kapasitas. Nilai 100 ditolak dan 101 diterima. |
| [KunciSekolahTest](src/test/java/apap/ti/_6/simbg_2406426012_be/service/KunciSekolahTest.java) | Menggunakan mock `JdbcTemplate` untuk memastikan konflik kunci PostgreSQL diterjemahkan menjadi konflik sinkronisasi dan galat koneksi tetap diteruskan. |

```powershell
.\gradlew.bat test --tests "*PorsiDistribusiTest" --tests "*DapurRequestDTOTest" --tests "*KunciSekolahTest"
```

### Security testing

Unit test memeriksa validasi token dan API key. Tes MockMvc mengecek respons
endpoint saat kredensial hilang, salah, atau aksesnya ditolak.

| Pengujian | Skenario |
| --- | --- |
| Unit [AksesDistribusiTests](src/test/java/apap/ti/_6/simbg_2406426012_be/AksesDistribusiTests.java) | JWT rusak, ditandatangani dengan secret berbeda, memakai algoritme yang keliru, belum berlaku, atau kedaluwarsa ditolak. Tes juga memeriksa batas akses berdasarkan peran dan dapur. |
| Unit [InternalApiKeyTest](src/test/java/apap/ti/_6/simbg_2406426012_be/config/InternalApiKeyTest.java) | API key yang tepat diterima. Key kosong atau berbeda ditolak. |
| Integrasi [EndpointDistribusiKelompokTests](src/test/java/apap/ti/_6/simbg_2406426012_be/EndpointDistribusiKelompokTests.java#L536) | `GET /api/pengiriman` tanpa JWT menghasilkan 401. Operator hanya melihat pengiriman sekolah yang ditugaskan, mendapat 403 untuk detail di luar cakupannya, dan tidak menerima kode konfirmasi dalam respons. |
| Integrasi [Simbg2406426012BeApplicationTests](src/test/java/apap/ti/_6/simbg_2406426012_be/Simbg2406426012BeApplicationTests.java#L64) | `GET /api/internal/dapur` tanpa API key atau dengan key yang salah menghasilkan 401. |

```powershell
.\gradlew.bat test --tests "*AksesDistribusiTests" --tests "*InternalApiKeyTest" --tests "*EndpointDistribusiKelompokTests.tokenOperatorMembatasiDaftarKonfirmasiDanTidakMembocorkanKode" --tests "*Simbg2406426012BeApplicationTests.daftarDapurInternalMenolakKeyKosongDanSalah"
```

## Load testing MBG3

JMeter 5.6.3 menguji `GET /api/pengiriman` selama 30 detik per skenario,
termasuk ramp-up 5 detik. Tiap pengguna menunggu 500 ms sebelum mengirim
request berikutnya. Semua request memakai token Profile dan diperiksa
apakah mendapat HTTP 200.

Tes 1, 5, dan 10 pengguna memakai backend lokal `127.0.0.1:8083`. Tes 50
pengguna memakai instance lokal terpisah dengan 31 pengiriman di PostgreSQL
baca-saja dan log SQL dimatikan.

| Pengguna bersamaan | Request | Rata-rata (ms) | p95 (ms) | Throughput (request/detik) | Error |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1 | 46 | 141,72 | 279,95 | 1,58 | 0% |
| 5 | 214 | 153,36 | 233,25 | 7,27 | 0% |
| 10 | 390 | 206,98 | 345,00 | 13,32 | 0% |
| 50 | 1.993 | 185,67 | 306,00 | 68,25 | 0% |

Semua 2.643 request mendapat HTTP 200. Dari 5 ke 10 pengguna, throughput naik
dari 7,27 ke 13,32 request/detik dan p95 naik dari 233,25 ke 345 ms. Laporan
HTML tes 50 pengguna tersimpan di bawah `build/load-testing/`.

**Statistik JMeter 1 pengguna**

![Tabel statistik JMeter untuk 1 pengguna](img/load-1.png)

**Statistik JMeter 5 pengguna**

![Tabel statistik JMeter untuk 5 pengguna](img/load-5.png)

**Statistik JMeter 10 pengguna**

![Tabel statistik JMeter untuk 10 pengguna](img/load-10.png)

**Statistik JMeter 50 pengguna**

![Tabel statistik JMeter untuk 50 pengguna](img/load-50.png)

### Mengulang load test

Jalankan MBG3 dengan data pengiriman uji, lalu ambil token Profile dari akun
yang bisa membuka daftar pengiriman. Jalankan skrip berikut dari root repo di
PowerShell. Isi `$jmeter` dengan lokasi `jmeter.bat` jika belum ada di PATH.
Ubah `$userCounts` menjadi `@(50)` untuk mengetes 50 pengguna saja.
Sesuaikan `$backendPort` dengan port MBG3. [Test plan JMeter](performance/mbg3-load.jmx)

```powershell
$jmeter = "jmeter.bat"
$backendPort = 8083
$userCounts = @(1, 5, 10, 50)

$outputDir = Join-Path $env:TEMP ("mbg3-load-" + (Get-Date -Format "yyyyMMdd-HHmmss"))
New-Item -ItemType Directory -Path $outputDir | Out-Null
$authFile = Join-Path $outputDir "auth.properties"
$tokenInput = Read-Host "Paste token akun uji tanpa awalan Bearer" -AsSecureString
$token = [System.Net.NetworkCredential]::new("", $tokenInput).Password
Set-Content -LiteralPath $authFile -Value "mbg3.token=$token" -Encoding ascii
Remove-Variable token, tokenInput

try {
    foreach ($users in $userCounts) {
        $reportDir = Join-Path $outputDir "report-$users"
        & $jmeter -n -t .\performance\mbg3-load.jmx -q $authFile "-Jport=$backendPort" "-Jusers=$users" -Jloops=-1 -Jramp=5 -Jduration=30 -Jpause_ms=500 -l "$outputDir\$users-users.jtl" -j "$outputDir\$users-users.log" -e -o $reportDir
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath "$reportDir\index.html")) {
            throw "Laporan JMeter untuk skenario $users pengguna gagal dibuat."
        }
    }
} finally {
    Remove-Item -LiteralPath $authFile
}

Invoke-Item (Join-Path $reportDir "index.html")
Write-Host "Semua laporan tersedia di $outputDir"
```

## Stress testing MBG3

Beban JMeter dinaikkan bertahap pada `GET /api/pengiriman`, memakai 31
pengiriman di PostgreSQL lokal baca-saja. Setiap tahap berjalan 20 detik
dengan ramp-up 5 detik dan jeda 500 ms per pengguna. Saat p95 mencapai
1.000 ms atau error rate mencapai 1%, beban diturunkan ke 10 pengguna
selama 15 detik untuk mengecek pemulihan. [Test plan JMeter](performance/mbg3-load.jmx)

| Pengguna bersamaan | Request | Rata-rata (ms) | p95 (ms) | Throughput (request/detik) | Error |
| --- | ---: | ---: | ---: | ---: | ---: |
| 50 | 1.158 | 242,16 | 616,25 | 59,40 | 0% |
| 100 | 1.407 | 759,28 | 1.000,00 | 68,74 | 0% |
| 10 (pemulihan) | 199 | 121,51 | 151,00 | 14,05 | 0% |

Pada 100 pengguna, p95 mencapai ambang 1.000 ms. Setelah beban turun ke 10
pengguna, p95 turun ke 151 ms. Semua 2.764 request mendapat HTTP 200.

Laporan HTML, sampel JMeter, dan `stress-summary.json` tersimpan di bawah
`build/stress-testing/`.

## Profiling JVM MBG3

Java Flight Recorder (JFR) merekam JVM saat 10 pengguna JMeter membuka
`GET /api/pengiriman`. Tes berjalan di instance MBG3 lokal terpisah dengan
31 pengiriman di PostgreSQL baca-saja dan log SQL dimatikan. Skenarionya
berlangsung 30 detik, dengan ramp-up 5 detik dan jeda 500 ms per pengguna.
Analisis memakai 29,3 detik yang tercatat di sampel JMeter untuk memisahkan
aktivitas selama tes dari startup JVM.

| Hasil selama pengujian | Nilai |
| --- | ---: |
| Respons HTTP 200 | 454 |
| Error | 0% |
| p95 | 132 ms |
| Throughput | 15,49 request/detik |
| Sampel eksekusi metode JVM | 447 |
| Sampel eksekusi dengan `PengirimanServiceImpl.view` di call stack | 158 |
| Event pembacaan socket PostgreSQL dengan `view` di call stack | 3.380 |

Daftar pengiriman memanggil `PengirimanServiceImpl.view` untuk setiap baris.
Di situ MBG3 mengambil riwayat satu per satu. Event socket di rekaman
memperlihatkan aktivitas komunikasi dengan PostgreSQL. Untuk menguji perbaikan
dengan query batch, hitung query SQL sebelum dan sesudah perubahan.
[Kode daftar Pengiriman](src/main/java/apap/ti/_6/simbg_2406426012_be/service/PengirimanServiceImpl.java#L302)

![Hasil analisis JFR dengan sampel eksekusi metode dan pembacaan socket PostgreSQL](img/profiling-analysis.png)

*Ringkasan call stack JFR selama skenario JMeter 10 pengguna pada daftar Pengiriman.*

File `mbg3-10-users.jfr`, `analysis.txt`, dan laporan JMeter tersimpan di bawah
`build/profiling/`.

## Monitoring MBG3 di server deployment

Prometheus mengambil metrik Spring Boot dari `backend:9091`. Dashboard Grafana
menampilkan status scrape, uptime, heap, non-heap, thread, CPU proses Java,
serta jumlah dan durasi jeda GC. [Buka MBG3 JVM Metrics](http://52.71.31.77:13003/d/mbg3-overview/mbg3-jvm-metrics)
Prometheus dan port metrik diakses lewat jaringan Compose. Jika `backend`
memakai jaringan khusus, masukkan Prometheus ke jaringan yang sama.

1. Publikasikan image MBG3 yang memuat profil `monitoring` melalui pipeline. Salin
   `compose.monitoring.yml` dan direktori `monitoring/` ke `~/simbg3-deploy` di server.
2. Di direktori tersebut, tambahkan `COMPOSE_FILE=compose.yaml:compose.monitoring.yml`
   ke `.env` Compose. Gunakan nama file Compose utama yang sebenarnya jika berbeda.
   Pengaturan ini juga dibaca oleh skrip deploy ketika memanggil `docker compose`.
3. Jalankan dari server:

   ```sh
   cd ~/simbg3-deploy
   docker compose config --services
   docker compose up -d backend prometheus grafana
   ```

4. Jika akses lewat URL server terkendala jaringan, buka tunnel SSH dengan
   `ssh -N -L 127.0.0.1:13003:127.0.0.1:13003 ubuntu@HOST_MBG3`.
   Buka [dashboard lewat tunnel](http://127.0.0.1:13003/d/mbg3-overview/mbg3-jvm-metrics).
   Jika port server diubah melalui `MBG3_GRAFANA_PORT`, sesuaikan port tujuan tunnel.
5. Cek bahwa **Status scrape MBG3** menampilkan **Online** dan panel heap, thread,
   serta uptime sudah berisi data. Buka Jadwal atau Pengiriman di aplikasi untuk
   melihat perubahan metrik. Panel jeda GC mulai terisi setelah JVM mencatat
   jeda pertama.

Untuk memperbarui dashboard pada instalasi yang sudah berjalan, salin
`monitoring/grafana/dashboards/mbg3.json` ke jalur yang sama di server, lalu jalankan
`docker compose restart grafana` dari direktori deployment.

## Format respons

Format respons API:

```json
{
  "status": 200,
  "message": "Success",
  "timestamp": "2026-10-23T10:00:00+07:00",
  "data": {}
}
```

Saat request gagal, `data` bernilai `null` dan `message` berisi penyebabnya.

## Daftar endpoint

### Beranda dan referensi

| Method | Endpoint | Keterangan |
| --- | --- | --- |
| `GET` | `/api/home` | Ringkasan dashboard distribusi |
| `GET` | `/api/dapur` | Daftar dapur |
| `GET` | `/api/kurir` | Daftar kurir |
| `GET` | `/api/internal/dapur` | Daftar dapur dengan header `X-API-KEY`. Filter opsional `updatedSince` memakai ISO-8601 dengan offset. |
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
| `GET` | `/api/jadwal` | Daftar jadwal dengan filter opsional `status` dan `tanggal` (`YYYY-MM-DD`) |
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

Untuk statistik, isi `period` dengan `BULANAN` atau `KUARTAL` dan sertakan `year`.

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
