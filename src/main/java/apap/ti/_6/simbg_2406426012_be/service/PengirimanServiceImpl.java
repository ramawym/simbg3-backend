package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Role;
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
import java.security.SecureRandom;
import java.util.stream.Collectors;

@Service
@Transactional
public class PengirimanServiceImpl implements PengirimanService {
    private final PengirimanRepository pr;
    private final JadwalDistribusiRepository jr;
    private final SekolahRepository sr;
    private final KurirRepository kr;
    private final RiwayatStatusPengirimanRepository hr;
    private final RiwayatStatusPengirimanService historyService;
    private final JdbcTemplate jdbc;
    private final ValidasiMenuDistribusi menu;
    private final KunciSekolah kunci;
    private final SecureRandom random = new SecureRandom();

    public PengirimanServiceImpl(PengirimanRepository p, JadwalDistribusiRepository j, SekolahRepository s,
            KurirRepository k, RiwayatStatusPengirimanRepository h, RiwayatStatusPengirimanService hs,
            JdbcTemplate jdbc, ValidasiMenuDistribusi menu, KunciSekolah kunci) {
        pr = p;
        jr = j;
        sr = s;
        kr = k;
        hr = h;
        historyService = hs;
        this.jdbc = jdbc;
        this.menu = menu;
        this.kunci = kunci;
    }

    private String req(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null || v.toString().isBlank())
            throw new IllegalArgumentException(k + " wajib diisi");
        return v.toString();
    }

    private String nextPengirimanId() {
        String id;
        do {
            long number = jdbc.queryForObject("select nextval('pengiriman_id_seq')", Long.class);
            id = "PGR%04d".formatted(number);
        } while (pr.existsById(id));
        return id;
    }

    private JadwalDistribusi jadwalForUpdate(String id) {
        var jadwal = jr.findForUpdate(id).orElseThrow(() -> new NoSuchElementException("Jadwal " + id + " tidak ditemukan"));
        AksesDistribusi.wajibDapur(jadwal.getDapur().getId());
        return jadwal;
    }

    private Pengiriman shipmentForUpdate(String id) {
        String jadwalId = pr.findJadwalIdByPengirimanId(id)
                .orElseThrow(() -> new NoSuchElementException("Pengiriman " + id + " tidak ditemukan"));
        jadwalForUpdate(jadwalId);
        return shipment(id);
    }

    private Pengiriman shipment(String id) {
        return pr.findById(id).orElseThrow(() -> new NoSuchElementException("Pengiriman " + id + " tidak ditemukan"));
    }

    public PengirimanResponseDTO create(Map<String, Object> r) {
        kunci.aksesPenugasan();
        JadwalDistribusi j = jadwalForUpdate(req(r, "jadwalId"));
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Alokasi hanya dapat ditambahkan pada jadwal Draf");
        Sekolah s = sr.findById(req(r, "sekolahId"))
                .orElseThrow(() -> new NoSuchElementException("Sekolah tidak ditemukan"));
        if (!layakDialokasikan(j, s))
            throw new IllegalStateException("Sekolah harus aktif, dilayani dapur jadwal, dan memiliki kebutuhan porsi");
        if (pr.existsByJadwalIdAndSekolahIdAndStatusNot(j.getId(), s.getId(), "DIBATALKAN"))
            throw new IllegalStateException("Sekolah sudah dialokasikan pada jadwal ini");
        int amount = Integer.parseInt(req(r, "jumlahPorsiDikirim"));
        if (amount < s.getKebutuhanPorsiHarian())
            throw new IllegalArgumentException("Jumlah porsi dikirim tidak boleh kurang dari kebutuhan sekolah");
        if (amount > j.getTotalPorsiTersedia() - j.getTotalPorsiDialokasikan())
            throw new IllegalStateException("Alokasi melebihi sisa porsi jadwal");
        return buatAlokasi(j, s, amount, menu.wajib(j, s));
    }

    private boolean layakDialokasikan(JadwalDistribusi jadwal, Sekolah sekolah) {
        return "AKTIF".equals(sekolah.getStatus()) && sekolah.getDapur() != null
                && jadwal.getDapur().getId().equals(sekolah.getDapur().getId())
                && sekolah.getKebutuhanPorsiHarian() != null && sekolah.getKebutuhanPorsiHarian() > 0;
    }

    public PengirimanResponseDTO buatAlokasi(JadwalDistribusi j, Sekolah s, int amount, String menuSiklusId) {
        OffsetDateTime now = WaktuDistribusi.now();
        Pengiriman p = new Pengiriman(nextPengirimanId(), j, s, null, s.getKebutuhanPorsiHarian(), amount,
                "DIJADWALKAN", null, null, null, null, null, null, null, now, now, null, menuSiklusId);
        p = pr.save(p);
        historyService.recordInitial(p, now);
        j.setTotalPorsiDialokasikan(j.getTotalPorsiDialokasikan() + amount);
        j.setUpdatedAt(now);
        jr.save(j);
        return view(p);
    }

    public PengirimanResponseDTO update(Map<String, Object> r) {
        Pengiriman p = shipmentForUpdate(req(r, "id"));
        if (!"DRAF".equals(p.getJadwal().getStatus()) || !"DIJADWALKAN".equals(p.getStatus()))
            throw new IllegalStateException("Alokasi hanya dapat diubah pada jadwal Draf dan status Dijadwalkan");
        int n = Integer.parseInt(req(r, "jumlahPorsiDikirim"));
        if (n < p.getKebutuhanPorsi())
            throw new IllegalArgumentException("Jumlah porsi dikirim kurang dari snapshot kebutuhan");
        int diff = n - p.getJumlahPorsiDikirim();
        if (diff > p.getJadwal().getTotalPorsiTersedia() - p.getJadwal().getTotalPorsiDialokasikan())
            throw new IllegalStateException("Alokasi melebihi sisa porsi jadwal");
        p.getJadwal().setTotalPorsiDialokasikan(p.getJadwal().getTotalPorsiDialokasikan() + diff);
        p.setJumlahPorsiDikirim(n);
        p.setUpdatedAt(WaktuDistribusi.now());
        pr.save(p);
        jr.save(p.getJadwal());
        return view(p);
    }

    public PengirimanResponseDTO cancel(String id) {
        Pengiriman p = shipmentForUpdate(id);
        if (!"DIJADWALKAN".equals(p.getStatus()) || !"DRAF".equals(p.getJadwal().getStatus()))
            throw new IllegalStateException("Alokasi tidak dapat dibatalkan");
        OffsetDateTime now = WaktuDistribusi.now();
        p.getJadwal().setTotalPorsiDialokasikan(p.getJadwal().getTotalPorsiDialokasikan() - p.getJumlahPorsiDikirim());
        jr.save(p.getJadwal());
        historyService.recordTransition(p, "DIBATALKAN", "Alokasi dibatalkan", now);
        return view(pr.save(p));
    }

    public GenerateAlokasiResponseDTO generate(String jid) {
        kunci.aksesPenugasan();
        JadwalDistribusi j = jadwalForUpdate(jid);
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Generate alokasi hanya tersedia untuk jadwal Draf");
        List<Sekolah> targets = sr.findByDapurIdAndStatus(j.getDapur().getId(), "AKTIF").stream()
                .filter(s -> layakDialokasikan(j, s))
                .filter(s -> !pr.existsByJadwalIdAndSekolahIdAndStatusNot(jid, s.getId(), "DIBATALKAN"))
                .toList();
        if (targets.isEmpty())
            return new GenerateAlokasiResponseDTO("Tidak ada sekolah aktif yang perlu dialokasikan", List.of());
        long needed = targets.stream().mapToLong(Sekolah::getKebutuhanPorsiHarian).sum();
        int remaining = j.getTotalPorsiTersedia() - j.getTotalPorsiDialokasikan();
        if (needed > remaining)
            throw new IllegalStateException(
                    "Kebutuhan alokasi melebihi sisa jadwal sebanyak " + (needed - remaining) + " porsi");
        var menuPerSekolah = targets.stream().collect(Collectors.toMap(Sekolah::getId, s -> menu.wajib(j, s)));
        var hasil = targets.stream()
                .map(s -> buatAlokasi(j, s, s.getKebutuhanPorsiHarian(), menuPerSekolah.get(s.getId()))).toList();
        return new GenerateAlokasiResponseDTO("Alokasi otomatis berhasil dibuat", hasil);
    }

    public PengirimanResponseDTO depart(Map<String, Object> r) {
        Pengiriman p = shipmentForUpdate(req(r, "id"));
        if (!"DIJADWALKAN".equals(p.getStatus()) || !"FINAL".equals(p.getJadwal().getStatus()))
            throw new IllegalStateException("Pengiriman hanya dapat diberangkatkan dari jadwal Final");
        Kurir k = kr.findById(req(r, "kurirId")).orElseThrow(() -> new NoSuchElementException("Kurir tidak ditemukan"));
        OffsetDateTime when = WaktuDistribusi.wib(OffsetDateTime.parse(req(r, "waktuBerangkat")));
        if (!when.toLocalDate().equals(p.getJadwal().getTanggalDistribusi()))
            throw new IllegalArgumentException("Tanggal waktuBerangkat harus sama dengan tanggal distribusi jadwal");
        p.setKurir(k);
        p.setWaktuBerangkat(when);
        p.setBatasWaktuTiba(when.plusMinutes(240));
        p.setKodeKonfirmasi(code());
        historyService.recordTransition(p, "DALAM_PERJALANAN", "Pengiriman diberangkatkan", when);
        return view(pr.save(p));
    }

    private String code() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 6; i++)
            b.append(chars.charAt(random.nextInt(chars.length())));
        return b.toString();
    }

    public PengirimanResponseDTO fail(Map<String, Object> r) {
        Pengiriman p = shipmentForUpdate(req(r, "id"));
        if (!"DALAM_PERJALANAN".equals(p.getStatus()))
            throw new IllegalStateException("Hanya pengiriman Dalam Perjalanan dapat ditandai Gagal");
        OffsetDateTime now = WaktuDistribusi.now();
        String reason = req(r, "alasan");
        p.setCatatanPenerimaan(reason);
        p.setJumlahPorsiDiterima(0);
        historyService.recordTransition(p, "GAGAL", reason, now);
        p = pr.save(p);
        finishIfComplete(p.getJadwal());
        return view(p);
    }

    public KonfirmasiRingkasResponseDTO checkConfirmation(Map<String, Object> r) {
        return summary(pengirimanUntukKonfirmasi(r, false));
    }

    public PengirimanResponseDTO confirm(Map<String, Object> r) {
        Pengiriman p = pengirimanUntukKonfirmasi(r, true);
        OffsetDateTime received = WaktuDistribusi.wib(OffsetDateTime.parse(req(r, "waktuDiterima")));
        if (received.isBefore(p.getWaktuBerangkat()))
            throw new IllegalArgumentException("Waktu diterima tidak boleh lebih awal daripada waktu berangkat");
        var aktor = AksesDistribusi.aktorSaatIni();
        String name = Objects.toString(r.get("namaPenerimaSekolah"), "").strip();
        if (name.isBlank()) {
            name = aktor == null ? req(r, "namaPenerimaSekolah") : aktor.nama();
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("Nama penerima wajib diisi");
        }
        p.setNamaPenerimaSekolah(name);
        p.setWaktuDiterima(received);
        p.setCatatanPenerimaan((String) r.get("catatanPenerimaan"));
        String next;
        String note = "Konfirmasi penerimaan sekolah";
        if (received.isAfter(p.getBatasWaktuTiba())) {
            long minutes = Duration.between(p.getWaktuBerangkat(), received).toMinutes();
            note = "Waktu penerimaan melewati batas 240 menit (" + minutes + " menit setelah berangkat)";
            next = "KEDALUWARSA";
            p.setJumlahPorsiDiterima(0);
        } else {
            String type = req(r, "jenisKonfirmasi").toUpperCase(Locale.ROOT);
            String condition = req(r, "kondisiPenerimaan").toUpperCase(Locale.ROOT).replace(' ', '_');
            if (!Set.of("BAIK", "SEBAGIAN_RUSAK", "RUSAK").contains(condition))
                throw new IllegalArgumentException("Kondisi penerimaan tidak valid");
            if ("TOLAK".equals(type)) {
                if (r.get("catatanPenerimaan") == null || r.get("catatanPenerimaan").toString().isBlank())
                    throw new IllegalArgumentException("Catatan penerimaan wajib diisi jika pengiriman ditolak");
                next = "DITOLAK";
                p.setJumlahPorsiDiterima(0);
                p.setKondisiPenerimaan(condition);
            } else if ("TERIMA".equals(type)) {
                int accepted = Integer.parseInt(req(r, "jumlahPorsiDiterima"));
                if (accepted < 1 || accepted > p.getJumlahPorsiDikirim())
                    throw new IllegalArgumentException("Jumlah diterima di luar rentang");
                p.setJumlahPorsiDiterima(accepted);
                if ("RUSAK".equals(condition))
                    throw new IllegalArgumentException("Kondisi Rusak hanya dapat digunakan jika penerimaan ditolak");
                p.setKondisiPenerimaan(condition);
                next = accepted < p.getJumlahPorsiDikirim() ? "DITERIMA_SEBAGIAN" : "DITERIMA";
                if ("DITERIMA_SEBAGIAN".equals(next) && (r.get("catatanPenerimaan") == null
                        || r.get("catatanPenerimaan").toString().isBlank()))
                    throw new IllegalArgumentException("Catatan penerimaan wajib diisi untuk penerimaan sebagian");
            } else
                throw new IllegalArgumentException("jenisKonfirmasi harus TERIMA atau TOLAK");
        }
        OffsetDateTime now = WaktuDistribusi.now();
        historyService.recordTransition(p, next, note, now);
        p = pr.save(p);
        finishIfComplete(p.getJadwal());
        return view(p);
    }

    private Pengiriman pengirimanUntukKonfirmasi(Map<String, Object> request, boolean simpan) {
        String id = req(request, "id");
        String kode = req(request, "kodeKonfirmasi").strip();
        if (simpan) {
            String jadwalId = pr.findJadwalIdByPengirimanId(id)
                    .orElseThrow(() -> new IllegalArgumentException("ID atau kode konfirmasi tidak valid"));
            jadwalForUpdate(jadwalId);
        }
        Pengiriman pengiriman = pr.findById(id)
                .filter(p -> AksesDistribusi.bolehSekolah(p.getSekolah()))
                .filter(p -> kode.equalsIgnoreCase(p.getKodeKonfirmasi()))
                .orElseThrow(() -> new IllegalArgumentException("ID atau kode konfirmasi tidak valid"));
        if (!"DALAM_PERJALANAN".equals(pengiriman.getStatus())) {
            throw new IllegalStateException("Pengiriman tidak sedang dalam perjalanan");
        }
        return pengiriman;
    }

    private void finishIfComplete(JadwalDistribusi j) {
        List<Pengiriman> active = pr.findByJadwalIdAndStatusNot(j.getId(), "DIBATALKAN");
        if (!active.isEmpty() && active.stream().allMatch(p -> PorsiDistribusi.STATUS_AKHIR.contains(p.getStatus()))) {
            j.setStatus("SELESAI");
            j.setUpdatedAt(WaktuDistribusi.now());
            jr.save(j);
        }
    }

    public PengirimanResponseDTO get(String id) {
        Pengiriman pengiriman = shipment(id);
        if (!bolehLihat(pengiriman)) {
            throw new AksesDistribusi.Terlarang();
        }
        return view(pengiriman);
    }

    @Transactional(readOnly = true)
    public List<PengirimanResponseDTO> list(String status, String dapurId, String q) {
        String query = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        String dapurScope = AksesDistribusi.filterDapur(dapurId);
        var aktor = AksesDistribusi.aktorSaatIni();
        return pr.findAll((root, specificationQuery, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            if (status != null && !status.isBlank()) filters.add(cb.equal(cb.upper(root.get("status")), status.toUpperCase(Locale.ROOT)));
            if (dapurScope != null && !dapurScope.isBlank()) {
                filters.add(cb.equal(root.get("jadwal").get("dapur").get("id"), dapurScope));
            }
            if (aktor != null && aktor.role() == Role.OPERATOR_SEKOLAH) {
                filters.add(cb.equal(root.get("sekolah").get("operatorSekolahId"), aktor.id()));
            }
            if (!query.isEmpty()) {
                filters.add(cb.or(cb.gt(cb.locate(cb.lower(root.get("id")), query), 0),
                        cb.gt(cb.locate(cb.lower(root.get("sekolah").get("namaSekolah")), query), 0)));
            }
            return cb.and(filters.toArray(Predicate[]::new));
        }, Sort.by(Sort.Order.desc("jadwal.tanggalDistribusi"), Sort.Order.asc("id"))).stream().map(this::view).toList();
    }

    private boolean bolehLihat(Pengiriman p) {
        var aktor = AksesDistribusi.aktorSaatIni();
        if (aktor != null && aktor.role() == Role.OPERATOR_SEKOLAH) {
            return AksesDistribusi.bolehSekolah(p.getSekolah());
        }
        return AksesDistribusi.bolehDapur(p.getJadwal().getDapur().getId());
    }

    public AntrianKonfirmasiResponseDTO queue() {
        List<AntrianKonfirmasiResponseDTO.Item> items = pr.findByStatusOrderByBatasWaktuTibaAsc("DALAM_PERJALANAN").stream()
                .filter(this::bolehLihat)
                .map(p -> new AntrianKonfirmasiResponseDTO.Item(p.getId(), p.getSekolah().getNamaSekolah(),
                        p.getJadwal().getDapur().getNamaDapur(), p.getKurir() == null ? "" : p.getKurir().getNama(),
                        p.getJumlahPorsiDikirim(), WaktuDistribusi.wib(p.getWaktuBerangkat()), WaktuDistribusi.wib(p.getBatasWaktuTiba())))
                .toList();
        return new AntrianKonfirmasiResponseDTO(
                items.isEmpty() ? "Semua pengiriman sudah dikonfirmasi." : "Antrian pengiriman menunggu konfirmasi",
                items);
    }

    private KonfirmasiRingkasResponseDTO summary(Pengiriman p) {
        return new KonfirmasiRingkasResponseDTO(p.getId(), p.getSekolah().getNamaSekolah(),
                p.getJadwal().getDapur().getNamaDapur(), p.getKurir() == null ? "" : p.getKurir().getNama(),
                p.getJumlahPorsiDikirim(), WaktuDistribusi.wib(p.getWaktuBerangkat()),
                WaktuDistribusi.wib(p.getBatasWaktuTiba()));
    }

    private PengirimanResponseDTO view(Pengiriman p) {
        List<RiwayatStatusResponseDTO> history = hr.findByPengirimanIdOrderByTanggalPerubahanAsc(p.getId()).stream()
                .map(h -> new RiwayatStatusResponseDTO(h.getId(), h.getStatusSebelumnya(), h.getStatusBaru(),
                        WaktuDistribusi.wib(h.getTanggalPerubahan()), h.getKeterangan(),
                        WaktuDistribusi.wib(h.getCreatedAt()), h.getDiubahOleh(), h.getNamaPelaku()))
                .toList();
        boolean statusAkhir = PorsiDistribusi.STATUS_AKHIR.contains(p.getStatus());
        Long durasi = statusAkhir && p.getWaktuBerangkat() != null && p.getWaktuDiterima() != null
                ? Duration.between(p.getWaktuBerangkat(), p.getWaktuDiterima()).toMinutes()
                : null;
        JadwalDistribusi jadwal = p.getJadwal();
        Sekolah sekolah = p.getSekolah();
        Kurir kurir = p.getKurir();
        var aktor = AksesDistribusi.aktorSaatIni();
        String kode = aktor != null && Set.of(Role.OPERATOR_SEKOLAH, Role.KOORDINATOR_BGN).contains(aktor.role())
                ? null : p.getKodeKonfirmasi();
        return new PengirimanResponseDTO(p.getId(), jadwal.getId(), sekolah.getId(),
                kurir == null ? null : kurir.getId(), p.getKebutuhanPorsi(), p.getJumlahPorsiDikirim(),
                p.getStatus(), kode, WaktuDistribusi.wib(p.getWaktuBerangkat()),
                WaktuDistribusi.wib(p.getBatasWaktuTiba()), statusAkhir ? PorsiDistribusi.diterima(p) : null, p.getKondisiPenerimaan(),
                p.getNamaPenerimaSekolah(), p.getCatatanPenerimaan(), WaktuDistribusi.wib(p.getCreatedAt()),
                WaktuDistribusi.wib(p.getUpdatedAt()), history, WaktuDistribusi.wib(p.getWaktuDiterima()),
                statusAkhir ? PorsiDistribusi.terbuang(p) : null, durasi, jadwal.getDapur().getId(),
                jadwal.getDapur().getNamaDapur(), sekolah.getNamaSekolah(), jadwal.getTanggalDistribusi(),
                jadwal.getStatus(), sekolah.getAlamat(), sekolah.getNamaKontak(), sekolah.getTeleponKontak(),
                kurir == null ? null : kurir.getNama(), kurir == null ? null : kurir.getPlatNomor(),
                p.getMenuSiklusId(), "NONAKTIF".equals(sekolah.getStatus()));
    }

    public BerandaResponseDTO dashboard() {
        LocalDate today = WaktuDistribusi.hariIni();
        YearMonth month = YearMonth.from(today);
        List<Pengiriman> current = pr.findByJadwal_TanggalDistribusiBetweenAndStatusIn(
                month.atDay(1), month.atEndOfMonth(), PorsiDistribusi.STATUS_AKHIR).stream().filter(this::bolehLihat).toList();
        long successes = countStatus(current, "DITERIMA") + countStatus(current, "DITERIMA_SEBAGIAN");
        long failed = countStatus(current, "KEDALUWARSA") + countStatus(current, "GAGAL");
        var aktor = AksesDistribusi.aktorSaatIni();
        long jadwalHariIni = aktor != null && aktor.role() == Role.OPERATOR_SEKOLAH
                ? pr.findByJadwal_TanggalDistribusi(today).stream().filter(this::bolehLihat)
                        .map(p -> p.getJadwal().getId()).distinct().count()
                : jr.findByTanggalDistribusi(today).stream().filter(j -> AksesDistribusi.bolehDapur(j.getDapur().getId())).count();
        long dalamPerjalanan = pr.findByStatusOrderByBatasWaktuTibaAsc("DALAM_PERJALANAN").stream()
                .filter(this::bolehLihat).count();
        return new BerandaResponseDTO(jadwalHariIni, dalamPerjalanan,
                current.isEmpty() ? 0.0 : successes * 100.0 / current.size(), failed,
                current.stream().mapToLong(PorsiDistribusi::terbuang).sum());
    }

    public StatistikResponseDTO statistics(String period, int year) {
        boolean quarter = "KUARTAL".equalsIgnoreCase(period);
        if (!quarter && !"BULANAN".equalsIgnoreCase(period)) {
            throw new IllegalArgumentException("period harus BULANAN atau KUARTAL");
        }
        if (year < 1 || year > 9999) {
            throw new IllegalArgumentException("year harus antara 1 dan 9999");
        }
        List<Pengiriman> all = pr.findByJadwal_TanggalDistribusiBetweenAndStatusIn(
                LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), PorsiDistribusi.STATUS_AKHIR)
                .stream().filter(this::bolehLihat).toList();
        Map<Integer, List<Pengiriman>> perPeriode = all.stream().collect(Collectors.groupingBy(p -> {
            int month = p.getJadwal().getTanggalDistribusi().getMonthValue();
            return quarter ? (month - 1) / 3 + 1 : month;
        }));
        List<StatistikResponseDTO.PeriodeDTO> rows = new ArrayList<>();
        for (int i = 1; i <= (quarter ? 4 : 12); i++) {
            List<Pengiriman> selected = perPeriode.getOrDefault(i, List.of());
            var total = PorsiDistribusi.total(selected);
            rows.add(new StatistikResponseDTO.PeriodeDTO(i, countStatus(selected, "DITERIMA"),
                    countStatus(selected, "DITERIMA_SEBAGIAN"), countStatus(selected, "DITOLAK"),
                    countStatus(selected, "KEDALUWARSA"), countStatus(selected, "GAGAL"),
                    total.porsiDikirim(), total.porsiDiterima(), total.porsiTerbuang()));
        }
        return new StatistikResponseDTO(quarter ? "KUARTAL" : "BULANAN", year, rows);
    }

    private long countStatus(List<Pengiriman> pengiriman, String status) {
        return pengiriman.stream().filter(p -> status.equals(p.getStatus())).count();
    }
}
