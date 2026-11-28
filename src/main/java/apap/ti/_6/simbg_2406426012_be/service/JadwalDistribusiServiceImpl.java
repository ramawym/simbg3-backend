package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.*;
import apap.ti._6.simbg_2406426012_be.dto.response.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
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
    private final PengirimanService pengirimanService;
    private final JdbcTemplate jdbc;
    private final ValidasiMenuDistribusi menu;
    private final KunciSekolah kunci;

    public JadwalDistribusiServiceImpl(JadwalDistribusiRepository r, DapurRepository d, SekolahRepository s,
            PengirimanRepository p, RiwayatStatusPengirimanService h, PengirimanService pengirimanService,
            JdbcTemplate jdbc, ValidasiMenuDistribusi menu, KunciSekolah kunci) {
        repo = r;
        dapurRepo = d;
        sekolahRepo = s;
        pengirimanRepo = p;
        historyService = h;
        this.pengirimanService = pengirimanService;
        this.jdbc = jdbc;
        this.menu = menu;
        this.kunci = kunci;
    }

    public JadwalResponseDTO create(Map<String, Object> r) {
        kunci.aksesPenugasan();
        String dapurId = required(r, "dapurId");
        LocalDate date = LocalDate.parse(required(r, "tanggalDistribusi"));
        int total = Integer.parseInt(required(r, "totalPorsiTersedia"));
        Dapur dapur = dapurUntukJadwal(dapurId);
        validasiJadwalBaru(dapur, date, total);
        menu.wajibAdaUntukDapur(dapurId, date);
        return dto(simpanJadwalBaru(dapur, date, total), false);
    }

    private Dapur dapurUntukJadwal(String dapurId) {
        AksesDistribusi.wajibDapur(dapurId);
        Dapur d = dapurRepo.findForUpdate(dapurId)
                .orElseThrow(() -> new NoSuchElementException("Dapur " + dapurId + " tidak ditemukan"));
        if (!"AKTIF".equals(d.getStatus())) {
            throw new IllegalStateException("Dapur nonaktif tidak dapat dipilih untuk jadwal baru");
        }
        return d;
    }

    private void validasiJadwalBaru(Dapur dapur, LocalDate date, int total) {
        if (date == null)
            throw new IllegalArgumentException("tanggalDistribusi wajib diisi");
        if (date.isBefore(WaktuDistribusi.hariIni()))
            throw new IllegalArgumentException("Tanggal distribusi tidak boleh di masa lalu");
        if (total < 1)
            throw new IllegalArgumentException("totalPorsiTersedia harus lebih dari 0");
        if (total > dapur.getKapasitasProduksiHarian())
            throw new IllegalStateException("totalPorsiTersedia " + total
                    + " melebihi kapasitas produksi harian dapur (" + dapur.getKapasitasProduksiHarian() + ")");
        if (repo.existsByDapurIdAndTanggalDistribusiAndStatusNot(dapur.getId(), date, "DIBATALKAN"))
            throw new IllegalStateException("Jadwal untuk dapur dan tanggal tersebut sudah ada");
    }

    private JadwalDistribusi simpanJadwalBaru(Dapur dapur, LocalDate date, int total) {
        OffsetDateTime now = WaktuDistribusi.now();
        String id;
        do {
            id = "JDL%04d".formatted(jdbc.queryForObject("select nextval('jadwal_distribusi_id_seq')", Long.class));
        } while (repo.existsById(id));
        return repo.save(new JadwalDistribusi(id, dapur, date, total, 0, "DRAF", null, now, now));
    }

    public SalinJadwalResponseDTO salin(String id, LocalDate tanggalDistribusi) {
        kunci.aksesPenugasan();
        JadwalDistribusi sumber = getForUpdate(id);
        Dapur dapur = dapurUntukJadwal(sumber.getDapur().getId());
        int tersedia = Math.min(sumber.getTotalPorsiTersedia(), dapur.getKapasitasProduksiHarian());
        validasiJadwalBaru(dapur, tanggalDistribusi, tersedia);

        var dilewati = new ArrayList<SalinJadwalResponseDTO.Dilewati>();
        var alokasi = new ArrayList<AlokasiSalinan>();
        var pengirimanSumber = pengirimanRepo.findByJadwalIdAndStatusNot(id, "DIBATALKAN").stream()
                .sorted(Comparator.comparing(p -> p.getSekolah().getId())).toList();
        for (Pengiriman pengiriman : pengirimanSumber) {
            Sekolah sekolah = pengiriman.getSekolah();
            String alasan = alasanLewati(sekolah, dapur);
            if (alasan == null) {
                var menuSiklus = menu.cari(dapur.getId(), tanggalDistribusi, sekolah);
                if (menuSiklus.isEmpty()) {
                    dilewati.add(new SalinJadwalResponseDTO.Dilewati(sekolah.getId(), "Tidak ada Menu Siklus DISETUJUI yang sesuai"));
                    continue;
                }
                long cadangan = Math.max(0L, (long) pengiriman.getJumlahPorsiDikirim() - pengiriman.getKebutuhanPorsi());
                alokasi.add(new AlokasiSalinan(sekolah, sekolah.getKebutuhanPorsiHarian() + cadangan, menuSiklus.get()));
            } else {
                dilewati.add(new SalinJadwalResponseDTO.Dilewati(sekolah.getId(), alasan));
            }
        }
        long diperlukan = alokasi.stream().mapToLong(AlokasiSalinan::porsi).sum();
        if (diperlukan > tersedia) {
            throw new IllegalStateException("Porsi tersedia kurang sebanyak " + (diperlukan - tersedia) + " porsi");
        }
        if (alokasi.isEmpty()) menu.wajibAdaUntukDapur(dapur.getId(), tanggalDistribusi);
        JadwalDistribusi salinan = simpanJadwalBaru(dapur, tanggalDistribusi, tersedia);
        var hasil = alokasi.stream().map(item -> {
            var pengiriman = pengirimanService.buatAlokasi(salinan, item.sekolah(), Math.toIntExact(item.porsi()),
                    item.menuSiklusId());
            return new SalinJadwalResponseDTO.Item(pengiriman.id(), pengiriman.sekolahId(),
                    pengiriman.jumlahPorsiDikirim());
        }).toList();
        return new SalinJadwalResponseDTO(salinan.getId(), tanggalDistribusi, salinan.getStatus(), tersedia,
                salinan.getTotalPorsiDialokasikan(), hasil, dilewati);
    }

    private record AlokasiSalinan(Sekolah sekolah, long porsi, String menuSiklusId) {}

    private String alasanLewati(Sekolah sekolah, Dapur dapur) {
        if (!"AKTIF".equals(sekolah.getStatus())) return "Sekolah NONAKTIF";
        if (sekolah.getDapur() == null || !dapur.getId().equals(sekolah.getDapur().getId())) {
            return "Sekolah tidak terdaftar pada dapur jadwal";
        }
        if (sekolah.getKebutuhanPorsiHarian() == null || sekolah.getKebutuhanPorsiHarian() < 1) {
            return "Sekolah belum memiliki kebutuhan porsi";
        }
        return null;
    }

    private JadwalDistribusi getForUpdate(String id) {
        var jadwal = repo.findForUpdate(id).orElseThrow(() -> new NoSuchElementException("Jadwal " + id + " tidak ditemukan"));
        AksesDistribusi.wajibDapur(jadwal.getDapur().getId());
        return jadwal;
    }

    private JadwalDistribusi getEntity(String id) {
        var jadwal = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Jadwal " + id + " tidak ditemukan"));
        AksesDistribusi.wajibDapur(jadwal.getDapur().getId());
        return jadwal;
    }

    public JadwalResponseDTO get(String id) { return dto(getEntity(id), true); }

    @Transactional(readOnly = true)
    public List<JadwalResponseDTO> list(String status, String dapurId, LocalDate tanggal, LocalDate dari,
            LocalDate sampai, String q) {
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            throw new IllegalArgumentException("Tanggal dari tidak boleh setelah tanggal sampai");
        }
        String query = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        String dapurScope = AksesDistribusi.filterDapur(dapurId);
        List<JadwalDistribusi> items = repo.findAll((root, specificationQuery, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            var date = root.<LocalDate>get("tanggalDistribusi");
            if (status != null && !status.isBlank()) filters.add(cb.equal(cb.upper(root.get("status")), status.toUpperCase(Locale.ROOT)));
            if (dapurScope != null && !dapurScope.isBlank()) filters.add(cb.equal(root.get("dapur").get("id"), dapurScope));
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
        kunci.aksesPenugasan();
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
        menu.validasiFinalisasi(j, alokasi);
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
                historyService.recordTransition(p, "DIBATALKAN", "Dibatalkan otomatis karena jadwal dibatalkan", now);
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
                p.getJumlahPorsiDikirim(), p.getJumlahPorsiDiterima(), p.getStatus(), p.getMenuSiklusId())).toList();
        long count = pengiriman.stream().filter(p -> !"DIBATALKAN".equals(p.getStatus()))
                .map(p -> p.getSekolah().getId()).distinct().count();
        return dto(jadwal, items, sekolahBelumDialokasikan(jadwal, pengiriman), count);
    }

    private List<JadwalResponseDTO.SekolahBelumDialokasikan> sekolahBelumDialokasikan(
            JadwalDistribusi jadwal, List<Pengiriman> pengiriman) {
        Set<String> teralokasi = pengiriman.stream().filter(p -> !"DIBATALKAN".equals(p.getStatus()))
                .map(p -> p.getSekolah().getId()).collect(Collectors.toSet());
        return sekolahRepo.findByDapurIdAndStatus(jadwal.getDapur().getId(), "AKTIF").stream()
                .filter(s -> s.getKebutuhanPorsiHarian() != null && s.getKebutuhanPorsiHarian() > 0)
                .filter(s -> !teralokasi.contains(s.getId()))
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
