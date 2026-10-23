package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.*;
import apap.ti._6.simbg_2406426012_be.dto.response.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import java.security.SecureRandom;

@Service
@Transactional
public class PengirimanServiceImpl implements PengirimanService {
    private final PengirimanRepository pr;
    private final JadwalDistribusiRepository jr;
    private final SekolahRepository sr;
    private final KurirRepository kr;
    private final RiwayatStatusPengirimanRepository hr;
    private final RiwayatStatusPengirimanService historyService;
    private final SecureRandom random = new SecureRandom();

    public PengirimanServiceImpl(PengirimanRepository p, JadwalDistribusiRepository j, SekolahRepository s,
            KurirRepository k, RiwayatStatusPengirimanRepository h, RiwayatStatusPengirimanService hs) {
        pr = p;
        jr = j;
        sr = s;
        kr = k;
        hr = h;
        historyService = hs;
    }

    private String req(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null || v.toString().isBlank())
            throw new IllegalArgumentException(k + " wajib diisi");
        return v.toString();
    }

    private String id(String prefix, long n) {
        return prefix + "%04d".formatted(n + 1);
    }

    private JadwalDistribusi jadwal(String id) {
        return jr.findById(id).orElseThrow(() -> new NoSuchElementException("Jadwal " + id + " tidak ditemukan"));
    }

    private Pengiriman shipment(String id) {
        return pr.findById(id).orElseThrow(() -> new NoSuchElementException("Pengiriman " + id + " tidak ditemukan"));
    }

    private void history(Pengiriman p, String old, String next, String note, OffsetDateTime at) {
        historyService.recordTransition(p, next, note, at);
    }

    public PengirimanResponseDTO create(Map<String, Object> r) {
        JadwalDistribusi j = jadwal(req(r, "jadwalId"));
        Sekolah s = sr.findById(req(r, "sekolahId"))
                .orElseThrow(() -> new NoSuchElementException("Sekolah tidak ditemukan"));
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Alokasi hanya dapat ditambahkan pada jadwal Draf");
        if (!"AKTIF".equals(s.getStatus()) || !s.getDapur().getId().equals(j.getDapur().getId()))
            throw new IllegalArgumentException("Sekolah harus aktif dan dilayani dapur jadwal");
        if (pr.existsByJadwalIdAndSekolahIdAndStatusNot(j.getId(), s.getId(), "DIBATALKAN"))
            throw new IllegalStateException("Sekolah sudah dialokasikan pada jadwal ini");
        int amount = Integer.parseInt(req(r, "jumlahPorsiDikirim"));
        if (amount < s.getKebutuhanPorsiHarian())
            throw new IllegalArgumentException("Jumlah porsi dikirim tidak boleh kurang dari kebutuhan sekolah");
        if (j.getTotalPorsiDialokasikan() + amount > j.getTotalPorsiTersedia())
            throw new IllegalStateException("Alokasi melebihi sisa porsi jadwal");
        OffsetDateTime now = OffsetDateTime.now();
        Pengiriman p = new Pengiriman(id("PGR", pr.count()), j, s, null, s.getKebutuhanPorsiHarian(), amount,
                "DIJADWALKAN", null, null, null, null, null, null, null, now, now);
        p = pr.save(p);
        history(p, null, "DIJADWALKAN", "Alokasi dibuat", now);
        j.setTotalPorsiDialokasikan(j.getTotalPorsiDialokasikan() + amount);
        j.setUpdatedAt(now);
        jr.save(j);
        return view(p);
    }

    public PengirimanResponseDTO update(Map<String, Object> r) {
        Pengiriman p = shipment(req(r, "id"));
        if (!"DRAF".equals(p.getJadwal().getStatus()) || !"DIJADWALKAN".equals(p.getStatus()))
            throw new IllegalStateException("Alokasi hanya dapat diubah pada jadwal Draf dan status Dijadwalkan");
        int n = Integer.parseInt(req(r, "jumlahPorsiDikirim"));
        if (n < p.getKebutuhanPorsi())
            throw new IllegalArgumentException("Jumlah porsi dikirim kurang dari snapshot kebutuhan");
        int diff = n - p.getJumlahPorsiDikirim();
        if (p.getJadwal().getTotalPorsiDialokasikan() + diff > p.getJadwal().getTotalPorsiTersedia())
            throw new IllegalStateException("Alokasi melebihi sisa porsi jadwal");
        p.getJadwal().setTotalPorsiDialokasikan(p.getJadwal().getTotalPorsiDialokasikan() + diff);
        p.setJumlahPorsiDikirim(n);
        p.setUpdatedAt(OffsetDateTime.now());
        pr.save(p);
        jr.save(p.getJadwal());
        return view(p);
    }

    public PengirimanResponseDTO cancel(String id) {
        Pengiriman p = shipment(id);
        if (!"DIJADWALKAN".equals(p.getStatus()) || !"DRAF".equals(p.getJadwal().getStatus()))
            throw new IllegalStateException("Alokasi tidak dapat dibatalkan");
        OffsetDateTime now = OffsetDateTime.now();
        p.getJadwal().setTotalPorsiDialokasikan(p.getJadwal().getTotalPorsiDialokasikan() - p.getJumlahPorsiDikirim());
        jr.save(p.getJadwal());
        history(p, "DIJADWALKAN", "DIBATALKAN", "Alokasi dibatalkan", now);
        return view(pr.save(p));
    }

    public GenerateAlokasiResponseDTO generate(String jid) {
        JadwalDistribusi j = jadwal(jid);
        if (!"DRAF".equals(j.getStatus()))
            throw new IllegalStateException("Generate alokasi hanya tersedia untuk jadwal Draf");
        List<Sekolah> targets = sr.findByDapurIdAndStatus(j.getDapur().getId(), "AKTIF").stream()
                .filter(s -> !pr.existsByJadwalIdAndSekolahIdAndStatusNot(jid, s.getId(), "DIBATALKAN")).toList();
        if (targets.isEmpty())
            return new GenerateAlokasiResponseDTO("Tidak ada sekolah aktif yang perlu dialokasikan", List.of());
        int needed = targets.stream().mapToInt(Sekolah::getKebutuhanPorsiHarian).sum(),
                remaining = j.getTotalPorsiTersedia() - j.getTotalPorsiDialokasikan();
        if (needed > remaining)
            throw new IllegalStateException(
                    "Kebutuhan alokasi melebihi sisa jadwal sebanyak " + (needed - remaining) + " porsi");
        List<PengirimanResponseDTO> out = new ArrayList<>();
        for (Sekolah s : targets)
            out.add(create(Map.of("jadwalId", jid, "sekolahId", s.getId(), "jumlahPorsiDikirim",
                    s.getKebutuhanPorsiHarian())));
        return new GenerateAlokasiResponseDTO("Alokasi otomatis berhasil dibuat", out);
    }

    public PengirimanResponseDTO depart(Map<String, Object> r) {
        Pengiriman p = shipment(req(r, "id"));
        if (!"DIJADWALKAN".equals(p.getStatus()) || !"FINAL".equals(p.getJadwal().getStatus()))
            throw new IllegalStateException("Pengiriman hanya dapat diberangkatkan dari jadwal Final");
        Kurir k = kr.findById(req(r, "kurirId")).orElseThrow(() -> new NoSuchElementException("Kurir tidak ditemukan"));
        OffsetDateTime when = OffsetDateTime.parse(req(r, "waktuBerangkat"));
        if (!when.toLocalDate().equals(p.getJadwal().getTanggalDistribusi()))
            throw new IllegalArgumentException("Tanggal waktuBerangkat harus sama dengan tanggal distribusi jadwal");
        p.setKurir(k);
        p.setWaktuBerangkat(when);
        p.setBatasWaktuTiba(when.plusMinutes(240));
        p.setKodeKonfirmasi(code());
        history(p, "DIJADWALKAN", "DALAM_PERJALANAN", "Pengiriman diberangkatkan", when);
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
        Pengiriman p = shipment(req(r, "id"));
        if (!"DALAM_PERJALANAN".equals(p.getStatus()))
            throw new IllegalStateException("Hanya pengiriman Dalam Perjalanan dapat ditandai Gagal");
        OffsetDateTime now = OffsetDateTime.now();
        String reason = req(r, "alasan");
        p.setCatatanPenerimaan(reason);
        history(p, "DALAM_PERJALANAN", "GAGAL", reason, now);
        p = pr.save(p);
        finishIfComplete(p.getJadwal());
        return view(p);
    }

    public KonfirmasiRingkasResponseDTO checkConfirmation(Map<String, Object> r) {
        Pengiriman p = shipment(req(r, "id"));
        if (!"DALAM_PERJALANAN".equals(p.getStatus())
                || !req(r, "kodeKonfirmasi").equalsIgnoreCase(p.getKodeKonfirmasi()))
            throw new IllegalArgumentException("ID atau kode konfirmasi tidak valid");
        return summary(p);
    }

    public PengirimanResponseDTO confirm(Map<String, Object> r) {
        Pengiriman p = shipment(req(r, "id"));
        if (!req(r, "kodeKonfirmasi").equalsIgnoreCase(p.getKodeKonfirmasi()))
            throw new IllegalArgumentException("Kode konfirmasi tidak valid");
        if (!"DALAM_PERJALANAN".equals(p.getStatus()))
            throw new IllegalStateException("Pengiriman tidak sedang dalam perjalanan");
        OffsetDateTime received = OffsetDateTime.parse(req(r, "waktuDiterima"));
        if (received.isBefore(p.getWaktuBerangkat()))
            throw new IllegalStateException("Waktu diterima tidak boleh lebih awal daripada waktu berangkat");
        String name = req(r, "namaPenerimaSekolah");
        p.setNamaPenerimaSekolah(name);
        p.setCatatanPenerimaan((String) r.get("catatanPenerimaan"));
        String next;
        if (received.isAfter(p.getBatasWaktuTiba())) {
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
                if (accepted < 0 || accepted > p.getJumlahPorsiDikirim())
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
        OffsetDateTime now = OffsetDateTime.now();
        history(p, "DALAM_PERJALANAN", next, "Konfirmasi penerimaan sekolah", now);
        p = pr.save(p);
        finishIfComplete(p.getJadwal());
        return view(p);
    }

    private void finishIfComplete(JadwalDistribusi j) {
        List<Pengiriman> active = pr.findByJadwalIdAndStatusNot(j.getId(), "DIBATALKAN");
        Set<String> finalStatuses = Set.of("DITERIMA", "DITERIMA_SEBAGIAN", "DITOLAK", "KEDALUWARSA", "GAGAL");
        if (!active.isEmpty() && active.stream().allMatch(p -> finalStatuses.contains(p.getStatus()))) {
            j.setStatus("SELESAI");
            j.setUpdatedAt(OffsetDateTime.now());
            jr.save(j);
        }
    }

    public PengirimanResponseDTO get(String id) {
        return view(shipment(id));
    }

    public List<PengirimanResponseDTO> list() {
        return pr.findAll().stream().map(this::view).toList();
    }

    public AntrianKonfirmasiResponseDTO queue() {
        List<AntrianKonfirmasiResponseDTO.Item> items = pr.findByStatusOrderByBatasWaktuTibaAsc("DALAM_PERJALANAN").stream()
                .map(p -> new AntrianKonfirmasiResponseDTO.Item(p.getId(), p.getSekolah().getNamaSekolah(),
                        p.getJadwal().getDapur().getNamaDapur(), p.getKurir() == null ? "" : p.getKurir().getNama(),
                        p.getJumlahPorsiDikirim(), p.getWaktuBerangkat(), p.getBatasWaktuTiba()))
                .toList();
        return new AntrianKonfirmasiResponseDTO(
                items.isEmpty() ? "Semua pengiriman sudah dikonfirmasi." : "Antrian pengiriman menunggu konfirmasi",
                items);
    }

    private KonfirmasiRingkasResponseDTO summary(Pengiriman p) {
        return new KonfirmasiRingkasResponseDTO(p.getId(),p.getSekolah().getNamaSekolah(),p.getJadwal().getDapur().getNamaDapur(),p.getKurir()==null?"":p.getKurir().getNama(),p.getJumlahPorsiDikirim(),p.getWaktuBerangkat(),p.getBatasWaktuTiba());
    }

    private PengirimanResponseDTO view(Pengiriman p) {
        List<RiwayatStatusResponseDTO> history=hr.findByPengirimanIdOrderByTanggalPerubahanAsc(p.getId()).stream().map(h->new RiwayatStatusResponseDTO(h.getId(),h.getStatusSebelumnya(),h.getStatusBaru(),h.getTanggalPerubahan(),h.getKeterangan(),h.getCreatedAt())).toList();
        return new PengirimanResponseDTO(p.getId(),p.getJadwal().getId(),p.getSekolah().getId(),p.getKurir()==null?null:p.getKurir().getId(),p.getKebutuhanPorsi(),p.getJumlahPorsiDikirim(),p.getStatus(),p.getKodeKonfirmasi(),p.getWaktuBerangkat(),p.getBatasWaktuTiba(),p.getJumlahPorsiDiterima(),p.getKondisiPenerimaan(),p.getNamaPenerimaSekolah(),p.getCatatanPenerimaan(),p.getCreatedAt(),p.getUpdatedAt(),history);
    }

    private final Set<String> finalStatuses = Set.of("DITERIMA", "DITERIMA_SEBAGIAN", "DITOLAK", "KEDALUWARSA",
            "GAGAL");

    private long wasted(Pengiriman p) {
        if ("DITERIMA".equals(p.getStatus()))
            return 0;
        if ("DITERIMA_SEBAGIAN".equals(p.getStatus()))
            return Math.max(0, p.getJumlahPorsiDikirim() - Optional.ofNullable(p.getJumlahPorsiDiterima()).orElse(0));
        return p.getJumlahPorsiDikirim();
    }

    public BerandaResponseDTO dashboard() {
        YearMonth month = YearMonth.now();
        List<Pengiriman> current = pr.findAll().stream()
                .filter(p -> YearMonth.from(p.getJadwal().getTanggalDistribusi()).equals(month)
                        && finalStatuses.contains(p.getStatus()))
                .toList();
        long successes = current.stream().filter(p -> Set.of("DITERIMA", "DITERIMA_SEBAGIAN").contains(p.getStatus()))
                .count();
        return new BerandaResponseDTO(jr.findByTanggalDistribusi(LocalDate.now()).size(),pr.countByStatus("DALAM_PERJALANAN"),current.isEmpty()?0.0:successes*100.0/current.size(),current.stream().filter(p->Set.of("KEDALUWARSA","GAGAL").contains(p.getStatus())).count(),current.stream().mapToLong(this::wasted).sum());
    }

    public StatistikResponseDTO statistics(String period, int year) {
        boolean quarter = "KUARTAL".equalsIgnoreCase(period);
        if (!quarter && !"BULANAN".equalsIgnoreCase(period))
            throw new IllegalArgumentException("period harus BULANAN atau KUARTAL");
        int count = quarter ? 4 : 12;
        List<StatistikResponseDTO.PeriodeDTO> rows = new ArrayList<>();
        List<Pengiriman> all = pr.findAll();
        for (int i = 1; i <= count; i++) {
            final int slot = i;
            List<Pengiriman> selected = all.stream()
                    .filter(p -> p.getJadwal().getTanggalDistribusi().getYear() == year
                            && (quarter ? (p.getJadwal().getTanggalDistribusi().getMonthValue() - 1) / 3 + 1 == slot
                                    : p.getJadwal().getTanggalDistribusi().getMonthValue() == slot)
                            && finalStatuses.contains(p.getStatus()))
                    .toList();
            long accepted = selected.stream().mapToLong(p -> Optional.ofNullable(p.getJumlahPorsiDiterima()).orElse(0)).sum();
            rows.add(new StatistikResponseDTO.PeriodeDTO(i,
                    selected.stream().filter(p -> "DITERIMA".equals(p.getStatus())).count(),
                    selected.stream().filter(p -> "DITERIMA_SEBAGIAN".equals(p.getStatus())).count(),
                    selected.stream().filter(p -> "DITOLAK".equals(p.getStatus())).count(),
                    selected.stream().filter(p -> "KEDALUWARSA".equals(p.getStatus())).count(),
                    selected.stream().filter(p -> "GAGAL".equals(p.getStatus())).count(),
                    selected.stream().mapToLong(Pengiriman::getJumlahPorsiDikirim).sum(),
                    accepted,
                    selected.stream().mapToLong(this::wasted).sum()));
        }
        return new StatistikResponseDTO(quarter ? "KUARTAL" : "BULANAN", year, rows);
    }
}
