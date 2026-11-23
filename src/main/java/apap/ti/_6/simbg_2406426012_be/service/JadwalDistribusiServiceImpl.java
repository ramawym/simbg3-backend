package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.*;
import apap.ti._6.simbg_2406426012_be.dto.response.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
@Transactional
public class JadwalDistribusiServiceImpl implements JadwalDistribusiService {
    private final JadwalDistribusiRepository repo;
    private final DapurRepository dapurRepo;
    private final SekolahRepository sekolahRepo;
    private final PengirimanRepository pengirimanRepo;
    private final RiwayatStatusPengirimanService historyService;

    public JadwalDistribusiServiceImpl(JadwalDistribusiRepository r, DapurRepository d, SekolahRepository s,
            PengirimanRepository p, RiwayatStatusPengirimanService h) {
        repo = r;
        dapurRepo = d;
        sekolahRepo = s;
        pengirimanRepo = p;
        historyService = h;
    }

    public JadwalResponseDTO create(Map<String, Object> r) {
        String dapurId = required(r, "dapurId");
        Dapur d = dapurRepo.findById(dapurId)
                .orElseThrow(() -> new NoSuchElementException("Dapur " + dapurId + " tidak ditemukan"));
        LocalDate date = LocalDate.parse(required(r, "tanggalDistribusi"));
        int total = Integer.parseInt(required(r, "totalPorsiTersedia"));
        if (date.isBefore(WaktuDistribusi.hariIni()))
            throw new IllegalArgumentException("Tanggal distribusi tidak boleh di masa lalu");
        if (total < 1)
            throw new IllegalArgumentException("totalPorsiTersedia harus lebih dari 0");
        if (total > d.getKapasitasProduksiHarian())
            throw new IllegalStateException("totalPorsiTersedia " + total
                    + " melebihi kapasitas produksi harian dapur (" + d.getKapasitasProduksiHarian() + ")");
        if (repo.existsByDapurIdAndTanggalDistribusiAndStatusNot(dapurId, date, "DIBATALKAN"))
            throw new IllegalStateException("Jadwal untuk dapur dan tanggal tersebut sudah ada");
        OffsetDateTime now = WaktuDistribusi.now();
        return dto(repo.save(
                new JadwalDistribusi("JDL%04d".formatted(repo.count() + 1), d, date, total, 0, "DRAF", null, now, now)), false);
    }

    private JadwalDistribusi getEntity(String id) {
        return repo.findById(id).orElseThrow(() -> new NoSuchElementException("Jadwal " + id + " tidak ditemukan"));
    }

    public JadwalResponseDTO get(String id) { return dto(getEntity(id), true); }

    public List<JadwalResponseDTO> list() {
        return repo.findAll().stream().map(j -> dto(j, false)).toList();
    }

    public List<JadwalResponseDTO> list(String status, LocalDate tanggal) {
        return repo.findAll().stream()
                .filter(j -> status == null || j.getStatus().equalsIgnoreCase(status))
                .filter(j -> tanggal == null || tanggal.equals(j.getTanggalDistribusi()))
                .map(j -> dto(j, false)).toList();
    }

    public JadwalResponseDTO update(Map<String, Object> r) {
        JadwalDistribusi j = getEntity(required(r, "id"));
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Hanya jadwal berstatus Draf yang dapat diubah");
int n = Integer.parseInt(required(r, "totalPorsiTersedia"));
if (n < 1)
    throw new IllegalArgumentException("totalPorsiTersedia harus lebih dari 0");
if (n < j.getTotalPorsiDialokasikan())
            throw new IllegalArgumentException("Total porsi tersedia tidak dapat kurang dari porsi yang dialokasikan");
        if (n > j.getDapur().getKapasitasProduksiHarian())
            throw new IllegalStateException("Total porsi melebihi kapasitas produksi dapur");
        j.setTotalPorsiTersedia(n);
        j.setUpdatedAt(WaktuDistribusi.now());
        return dto(repo.save(j), false);
    }

    public JadwalResponseDTO finalizePlan(String id) {
        JadwalDistribusi j = getEntity(id);
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Hanya jadwal Draf yang dapat difinalisasi");
        List<Sekolah> active = sekolahRepo.findByDapurIdAndStatus(j.getDapur().getId(), "AKTIF");
        if (active.isEmpty())
            throw new IllegalStateException("Jadwal tidak dapat difinalisasi karena belum ada sekolah aktif");
        if (pengirimanRepo.findByJadwalIdAndStatusNot(id, "DIBATALKAN").isEmpty())
            throw new IllegalStateException("Jadwal harus memiliki minimal satu alokasi sebelum finalisasi");
        for (Sekolah s : active)
            if (!pengirimanRepo.existsByJadwalIdAndSekolahIdAndStatusNot(id, s.getId(), "DIBATALKAN"))
                throw new IllegalStateException("Semua sekolah aktif harus dialokasikan sebelum finalisasi");
        j.setStatus("FINAL");
        j.setUpdatedAt(WaktuDistribusi.now());
        return dto(repo.save(j), false);
    }

    public JadwalResponseDTO cancel(Map<String, Object> r) {
        JadwalDistribusi j = getEntity(required(r, "id"));
        if (!List.of("DRAF", "FINAL").contains(j.getStatus()))
            throw new IllegalStateException("Jadwal tidak dapat dibatalkan pada status " + j.getStatus());
        String alasan = required(r, "alasanPembatalan");
        List<Pengiriman> shipments = pengirimanRepo.findByJadwalId(j.getId());
        if (shipments.stream().anyMatch(p -> !Set.of("DIJADWALKAN", "DIBATALKAN").contains(p.getStatus())))
            throw new IllegalStateException(
                    "Jadwal tidak dapat dibatalkan karena ada pengiriman yang sudah diberangkatkan");
        OffsetDateTime now = WaktuDistribusi.now();
        for (Pengiriman p : shipments)
            if ("DIJADWALKAN".equals(p.getStatus())) {
                historyService.recordTransition(p, "DIBATALKAN", "Dibatalkan otomatis karena jadwal dibatalkan", now);
                pengirimanRepo.save(p);
            }
        j.setTotalPorsiDialokasikan(0);
        j.setStatus("DIBATALKAN");
        j.setAlasanPembatalan(alasan);
        j.setUpdatedAt(now);
        return dto(repo.save(j), false);
    }

    private JadwalResponseDTO dto(JadwalDistribusi j, boolean includeShipments) {
        List<PengirimanRingkasResponseDTO> items = includeShipments ? pengirimanRepo.findByJadwalId(j.getId()).stream()
                .map(p -> new PengirimanRingkasResponseDTO(p.getId(), p.getSekolah().getId(),
                        p.getSekolah().getNamaSekolah(), j.getTanggalDistribusi(), p.getKebutuhanPorsi(),
                        p.getJumlahPorsiDikirim(), p.getJumlahPorsiDiterima(), p.getStatus())).toList() : List.of();
        return new JadwalResponseDTO(j.getId(), j.getDapur().getId(), j.getDapur().getNamaDapur(),
                j.getTanggalDistribusi(), j.getTotalPorsiTersedia(), j.getTotalPorsiDialokasikan(),
                j.getTotalPorsiTersedia() - j.getTotalPorsiDialokasikan(), j.getStatus(), j.getAlasanPembatalan(),
                WaktuDistribusi.wib(j.getCreatedAt()), WaktuDistribusi.wib(j.getUpdatedAt()), items);
    }

    private String required(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null || v.toString().isBlank())
            throw new IllegalArgumentException(k + " wajib diisi");
        return v.toString();
    }
}
