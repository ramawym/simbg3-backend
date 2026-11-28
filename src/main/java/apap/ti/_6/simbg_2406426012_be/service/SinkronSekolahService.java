package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.model.JenjangSekolah;
import apap.ti._6.simbg_2406426012_be.model.Sekolah;
import apap.ti._6.simbg_2406426012_be.repository.DapurRepository;
import apap.ti._6.simbg_2406426012_be.repository.JadwalDistribusiRepository;
import apap.ti._6.simbg_2406426012_be.repository.PengirimanRepository;
import apap.ti._6.simbg_2406426012_be.repository.SekolahRepository;
import apap.ti._6.simbg_2406426012_be.service.SekolahClient.SekolahMbg2;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SinkronSekolahService {
    private static final Logger log = LoggerFactory.getLogger(SinkronSekolahService.class);
    private final SekolahClient client;
    private final SekolahRepository repository;
    private final TransactionTemplate transaction;
    private final KunciSekolah kunci;
    private final JadwalDistribusiRepository jadwal;
    private final PengirimanRepository pengiriman;
    private final RiwayatStatusPengirimanService riwayat;
    private final DapurRepository dapur;
    private final boolean seederKonfigurasi;

    public SinkronSekolahService(SekolahClient client, SekolahRepository repository, TransactionTemplate transaction,
            KunciSekolah kunci, JadwalDistribusiRepository jadwal, PengirimanRepository pengiriman,
            RiwayatStatusPengirimanService riwayat, DapurRepository dapur,
            @Value("${SEED_KONFIGURASI_SEKOLAH:false}") boolean seederKonfigurasi) {
        this.client = client;
        this.repository = repository;
        this.transaction = transaction;
        this.kunci = kunci;
        this.jadwal = jadwal;
        this.pengiriman = pengiriman;
        this.riwayat = riwayat;
        this.dapur = dapur;
        this.seederKonfigurasi = seederKonfigurasi;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void saatStartup() {
        otomatis(true);
    }

    @Scheduled(fixedDelayString = "${MASTER_SYNC_INTERVAL_MENIT:5}",
            initialDelayString = "${MASTER_SYNC_INTERVAL_MENIT:5}", timeUnit = TimeUnit.MINUTES)
    public void berkala() {
        otomatis(false);
    }

    private void otomatis(boolean semua) {
        if (client.configured()) {
            try {
                tarik(semua);
            } catch (RuntimeException e) {
                log.warn("Sinkronisasi sekolah MBG2 gagal. Replika terakhir digunakan", e);
            }
        }
    }

    public Hasil tarik(boolean semua) {
        return transaction.execute(status -> {
            kunci.mulaiSinkron();
            OffsetDateTime kursor = semua ? null : kunci.kursorTarik();
            boolean sinkronPertama = seederKonfigurasi && repository.count() == 0;
            List<SekolahMbg2> perubahan = client.fetch(kursor);
            Hasil hasil = upsert(perubahan);
            if (sinkronPertama && hasil.jumlahDitambahkan() > 0) isiKonfigurasiAwal();
            // Push tidak memajukan kursor. Tarikan berikutnya tetap menemukan push lama yang gagal dikirim.
            perubahan.stream().map(SekolahMbg2::updatedAt).filter(Objects::nonNull)
                    .max(OffsetDateTime.timeLineOrder()).ifPresent(kunci::simpanKursorTarik);
            return hasil;
        });
    }

    private void isiKonfigurasiAwal() {
        var dapurAktif = dapur.findAll(Sort.by("id")).stream()
                .filter(item -> "AKTIF".equals(item.getStatus()))
                .toList();
        if (dapurAktif.isEmpty()) return;

        int indeks = 0;
        for (Sekolah item : repository.findAll(Sort.by("id"))) {
            if (item.getDapur() != null || !"AKTIF".equals(item.getStatus())) continue;
            var tujuan = dapurAktif.get(indeks++ % dapurAktif.size());
            item.setDapur(tujuan);
            item.setKebutuhanPorsiHarian(Math.min(100, tujuan.getKapasitasProduksiHarian()));
        }
    }

    public Hasil terapkan(List<SekolahMbg2> perubahan) {
        return transaction.execute(status -> {
            kunci.mulaiSinkron();
            return upsert(perubahan);
        });
    }

    private Hasil upsert(List<SekolahMbg2> perubahan) {
        kunci.aksesPenugasan();
        int ditambah = 0;
        int diperbarui = 0;
        OffsetDateTime waktu = WaktuDistribusi.now();
        for (SekolahMbg2 data : perubahan) {
            Sekolah sekolah = repository.findForUpdate(data.id()).orElseGet(Sekolah::new);
            boolean baru = sekolah.getId() == null;
            if (!baru && sekolah.getUpdatedAtMbg2() != null
                    && (data.updatedAt() == null || data.updatedAt().isBefore(sekolah.getUpdatedAtMbg2()))) {
                continue;
            }
            JenjangSekolah jenjang = JenjangSekolah.wajib(data.jenjang());
            String status = Objects.toString(data.statusMitra(), "").strip();
            boolean aktif = "AKTIF".equalsIgnoreCase(status);
            if (!aktif && !"NONAKTIF".equalsIgnoreCase(status)) {
                throw new IllegalArgumentException("Status mitra sekolah harus AKTIF atau NONAKTIF");
            }
            sekolah.setId(data.id());
            sekolah.setNpsn(data.npsn());
            sekolah.setNamaSekolah(data.namaSekolah());
            sekolah.setJenjang(jenjang.name());
            sekolah.setAlamat(data.alamatLengkap());
            sekolah.setStatus(aktif ? "AKTIF" : "NONAKTIF");
            String operatorId = Objects.toString(data.operatorSekolahId(), "").strip();
            sekolah.setOperatorSekolahId(operatorId.isEmpty() ? null : operatorId);
            sekolah.setUpdatedAtMbg2(data.updatedAt());
            sekolah.setTerakhirSinkronAt(waktu);
            sekolah.setUpdatedAt(waktu);
            if (baru) {
                sekolah.setCreatedAt(waktu);
                ditambah++;
            } else {
                diperbarui++;
            }
            repository.save(sekolah);
            if (!aktif) batalkanAlokasiDraf(sekolah.getId(), waktu);
        }
        return new Hasil(ditambah, diperbarui, waktu);
    }

    private void batalkanAlokasiDraf(String sekolahId, OffsetDateTime waktu) {
        for (String jadwalId : pengiriman.cariJadwalDrafUntukSekolah(sekolahId)) {
            var rencana = jadwal.findForUpdate(jadwalId).orElseThrow();
            if (!"DRAF".equals(rencana.getStatus())) continue;
            var alokasi = pengiriman.findByJadwalIdAndSekolahIdAndStatus(jadwalId, sekolahId, "DIJADWALKAN");
            for (var p : alokasi) {
                riwayat.recordSystemTransition(p, "DIBATALKAN", "Sekolah dinonaktifkan di MBG2", waktu);
                rencana.setTotalPorsiDialokasikan(rencana.getTotalPorsiDialokasikan() - p.getJumlahPorsiDikirim());
                rencana.setUpdatedAt(waktu);
            }
        }
    }

    public record Hasil(int jumlahDitambahkan, int jumlahDiperbarui, OffsetDateTime waktuSinkron) {
        @JsonProperty("ditambah")
        public int ditambah() { return jumlahDitambahkan; }

        @JsonProperty("diperbarui")
        public int diperbarui() { return jumlahDiperbarui; }

        @JsonProperty("terakhirSinkronAt")
        public OffsetDateTime terakhirSinkronAt() { return waktuSinkron; }
    }
}
