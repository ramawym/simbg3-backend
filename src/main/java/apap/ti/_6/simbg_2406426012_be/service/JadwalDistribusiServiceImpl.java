package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.*;
import apap.ti._6.simbg_2406426012_be.dto.response.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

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
        Dapur d = dapurRepo.findForUpdate(dapurId)
                .orElseThrow(() -> new NoSuchElementException("Dapur " + dapurId + " tidak ditemukan"));
        if (!"AKTIF".equals(d.getStatus())) {
            throw new IllegalStateException("Dapur nonaktif tidak dapat dipilih untuk jadwal baru");
        }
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

    private JadwalDistribusi getForUpdate(String id) {
        return repo.findForUpdate(id).orElseThrow(() -> new NoSuchElementException("Jadwal " + id + " tidak ditemukan"));
    }

    private JadwalDistribusi getEntity(String id) {
        return repo.findById(id).orElseThrow(() -> new NoSuchElementException("Jadwal " + id + " tidak ditemukan"));
    }

    public JadwalResponseDTO get(String id) { return dto(getEntity(id), true); }

    @Transactional(readOnly = true)
    public List<JadwalResponseDTO> list(String status, String dapurId, LocalDate tanggal, LocalDate dari,
            LocalDate sampai, String q) {
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            throw new IllegalArgumentException("Tanggal dari tidak boleh setelah tanggal sampai");
        }
        String query = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        List<JadwalDistribusi> items = repo.findAll((root, specificationQuery, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            var date = root.<LocalDate>get("tanggalDistribusi");
            if (status != null && !status.isBlank()) filters.add(cb.equal(cb.upper(root.get("status")), status.toUpperCase(Locale.ROOT)));
            if (dapurId != null && !dapurId.isBlank()) filters.add(cb.equal(root.get("dapur").get("id"), dapurId));
            if (tanggal != null) filters.add(cb.equal(date, tanggal));
            if (dari != null) filters.add(cb.greaterThanOrEqualTo(date, dari));
            if (sampai != null) filters.add(cb.lessThanOrEqualTo(date, sampai));
            if (!query.isEmpty()) {
                filters.add(cb.or(cb.gt(cb.locate(cb.lower(root.get("id")), query), 0),
                        cb.gt(cb.locate(cb.lower(root.get("dapur").get("namaDapur")), query), 0)));
            }
            return cb.and(filters.toArray(Predicate[]::new));
        }, Sort.by(Sort.Order.desc("tanggalDistribusi"), Sort.Order.asc("id")));
        if (items.isEmpty()) return List.of();
        var counts = pengirimanRepo.hitungSekolahTeralokasi(items.stream().map(JadwalDistribusi::getId).toList()).stream()
                .collect(Collectors.toMap(PengirimanRepository.JumlahSekolah::getJadwalId,
                        PengirimanRepository.JumlahSekolah::getJumlah));
        return items.stream().map(j -> dto(j, List.of(), List.of(), counts.getOrDefault(j.getId(), 0L))).toList();
    }

    public JadwalResponseDTO update(Map<String, Object> r) {
        JadwalDistribusi j = getForUpdate(required(r, "id"));
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Hanya jadwal berstatus Draf yang dapat diubah");
        int n = Integer.parseInt(required(r, "totalPorsiTersedia"));
        if (n < 1)
            throw new IllegalArgumentException("totalPorsiTersedia harus lebih dari 0");
        if (n < j.getTotalPorsiDialokasikan())
            throw new IllegalArgumentException("Total porsi tersedia tidak dapat kurang dari porsi yang dialokasikan");
        Dapur dapur = dapurRepo.findForUpdate(j.getDapur().getId())
                .orElseThrow(() -> new NoSuchElementException("Dapur tidak ditemukan"));
        if (n > dapur.getKapasitasProduksiHarian())
            throw new IllegalStateException("Total porsi melebihi kapasitas produksi dapur");
        j.setTotalPorsiTersedia(n);
        j.setUpdatedAt(WaktuDistribusi.now());
        return dto(repo.save(j), false);
    }

    public JadwalResponseDTO finalizePlan(String id) {
        JadwalDistribusi j = getForUpdate(id);
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Hanya jadwal Draf yang dapat difinalisasi");
        var alokasi = pengirimanRepo.findByJadwalIdAndStatusNot(id, "DIBATALKAN");
        var belum = sekolahBelumDialokasikan(j, alokasi);
        if (!belum.isEmpty()) {
            String daftar = belum.stream().map(s -> s.namaSekolah() + " (" + s.id() + ")")
                    .collect(Collectors.joining(", "));
            throw new IllegalStateException("Sekolah belum dialokasikan: " + daftar);
        }
        if (alokasi.isEmpty()) {
            throw new IllegalStateException("Jadwal harus memiliki minimal satu alokasi sebelum finalisasi");
        }
        j.setStatus("FINAL");
        j.setUpdatedAt(WaktuDistribusi.now());
        return dto(repo.save(j), false);
    }

    public JadwalResponseDTO cancel(Map<String, Object> r) {
        JadwalDistribusi j = getForUpdate(required(r, "id"));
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
                historyService.recordSystemTransition(p, "DIBATALKAN", "Dibatalkan otomatis karena jadwal dibatalkan", now);
                pengirimanRepo.save(p);
            }
        j.setTotalPorsiDialokasikan(0);
        j.setStatus("DIBATALKAN");
        j.setAlasanPembatalan(alasan);
        j.setUpdatedAt(now);
        return dto(repo.save(j), false);
    }

    private JadwalResponseDTO dto(JadwalDistribusi jadwal, boolean detail) {
        if (!detail) {
            var count = pengirimanRepo.hitungSekolahTeralokasi(List.of(jadwal.getId())).stream()
                    .mapToLong(PengirimanRepository.JumlahSekolah::getJumlah).sum();
            return dto(jadwal, List.of(), List.of(), count);
        }
        List<Pengiriman> pengiriman = pengirimanRepo.findByJadwalId(jadwal.getId());
        var items = pengiriman.stream().map(p -> new PengirimanRingkasResponseDTO(p.getId(), p.getSekolah().getId(),
                p.getSekolah().getNamaSekolah(), jadwal.getTanggalDistribusi(), p.getKebutuhanPorsi(),
                p.getJumlahPorsiDikirim(), p.getJumlahPorsiDiterima(), p.getStatus())).toList();
        long count = pengiriman.stream().filter(p -> !"DIBATALKAN".equals(p.getStatus()))
                .map(p -> p.getSekolah().getId()).distinct().count();
        return dto(jadwal, items, sekolahBelumDialokasikan(jadwal, pengiriman), count);
    }

    private List<JadwalResponseDTO.SekolahBelumDialokasikan> sekolahBelumDialokasikan(
            JadwalDistribusi jadwal, List<Pengiriman> pengiriman) {
        Set<String> teralokasi = pengiriman.stream().filter(p -> !"DIBATALKAN".equals(p.getStatus()))
                .map(p -> p.getSekolah().getId()).collect(Collectors.toSet());
        return sekolahRepo.findByDapurIdAndStatus(jadwal.getDapur().getId(), "AKTIF").stream()
                .filter(s -> s.getKebutuhanPorsiHarian() != null && !teralokasi.contains(s.getId()))
                .sorted(Comparator.comparing(Sekolah::getNamaSekolah).thenComparing(Sekolah::getId))
                .map(s -> new JadwalResponseDTO.SekolahBelumDialokasikan(s.getId(), s.getNamaSekolah()))
                .toList();
    }

    private JadwalResponseDTO dto(JadwalDistribusi j, List<PengirimanRingkasResponseDTO> items,
            List<JadwalResponseDTO.SekolahBelumDialokasikan> belum, long count) {
        return new JadwalResponseDTO(j.getId(), j.getDapur().getId(), j.getDapur().getNamaDapur(),
                j.getTanggalDistribusi(), j.getTotalPorsiTersedia(), j.getTotalPorsiDialokasikan(),
                j.getTotalPorsiTersedia() - j.getTotalPorsiDialokasikan(), j.getStatus(), j.getAlasanPembatalan(),
                WaktuDistribusi.wib(j.getCreatedAt()), WaktuDistribusi.wib(j.getUpdatedAt()), items, count, belum);
    }

    private String required(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null || v.toString().isBlank())
            throw new IllegalArgumentException(k + " wajib diisi");
        return v.toString();
    }
}
