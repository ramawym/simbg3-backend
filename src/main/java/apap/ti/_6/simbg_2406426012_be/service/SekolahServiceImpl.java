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
public class SekolahServiceImpl implements SekolahService {
    private final SekolahRepository sekolahRepo;
    private final DapurRepository dapurRepo;
    private final PengirimanRepository pengirimanRepo;

    public SekolahServiceImpl(SekolahRepository s, DapurRepository d, PengirimanRepository p) {
        sekolahRepo = s;
        dapurRepo = d;
        pengirimanRepo = p;
    }

    private String kodeJenjang(String jenjang) {
        return jenjang == null ? null : jenjang.strip().toUpperCase(Locale.ROOT).replace('/', '_');
    }

    private Dapur dapur(String id) {
        Dapur dapur = dapurRepo.findForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Dapur " + id + " tidak ditemukan"));
        if (!"AKTIF".equals(dapur.getStatus())) {
            throw new IllegalStateException("Dapur nonaktif tidak dapat menerima penugasan sekolah");
        }
        return dapur;
    }

    private String nextId() {
        return "SKL%04d".formatted(sekolahRepo.count() + 1);
    }

    public SekolahResponseDTO create(Map<String, Object> r) {
        String n = String.valueOf(r.get("npsn"));
        if (!n.matches("\\d{8}"))
            throw new IllegalArgumentException("NPSN harus terdiri dari 8 digit");
        if (sekolahRepo.existsByNpsn(n))
            throw new IllegalStateException("NPSN " + n + " sudah terdaftar");
        Dapur d = dapur(String.valueOf(r.get("dapurId")));
        int needs = Integer.parseInt(r.get("kebutuhanPorsiHarian").toString());
        if (needs < 1)
            throw new IllegalArgumentException("Kebutuhan porsi harus lebih dari 0");
        if (needs > d.getKapasitasProduksiHarian())
            throw new IllegalStateException("Kebutuhan porsi melebihi kapasitas produksi dapur");
        OffsetDateTime now = WaktuDistribusi.now();
        return dto(sekolahRepo.save(new Sekolah(nextId(), d, n, str(r, "namaSekolah"), kodeJenjang(str(r, "jenjang")), str(r, "alamat"),
                        needs, str(r, "namaKontak"), str(r, "teleponKontak"), "AKTIF", now, now)));
    }

    public SekolahResponseDTO update(Map<String, Object> r) {
        Sekolah s = getEntity(str(r, "id"));
        if (r.containsKey("npsn")) {
            String n = str(r, "npsn");
            if (!n.matches("\\d{8}"))
                throw new IllegalArgumentException("NPSN harus terdiri dari 8 digit");
            if (!n.equals(s.getNpsn()) && sekolahRepo.existsByNpsn(n))
                throw new IllegalStateException("NPSN " + n + " sudah terdaftar");
            s.setNpsn(n);
        }
        if (r.containsKey("dapurId") && !str(r, "dapurId").equals(s.getDapur().getId())) {
            if (pengirimanRepo.existsBySekolahIdAndStatusIn(s.getId(), List.of("DIJADWALKAN", "DALAM_PERJALANAN")))
                throw new IllegalStateException(
                        "Dapur tidak dapat diubah karena sekolah masih memiliki pengiriman Dijadwalkan atau Dalam Perjalanan");
            s.setDapur(dapur(str(r, "dapurId")));
        }
        if (r.containsKey("kebutuhanPorsiHarian")) {
            dapurRepo.findForUpdate(s.getDapur().getId())
                    .orElseThrow(() -> new NoSuchElementException("Dapur tidak ditemukan"));
            int n = Integer.parseInt(r.get("kebutuhanPorsiHarian").toString());
            if (n < 1)
                throw new IllegalArgumentException("Kebutuhan porsi harus lebih dari 0");
            s.setKebutuhanPorsiHarian(n);
        }
        if (r.containsKey("namaSekolah"))
            s.setNamaSekolah(str(r, "namaSekolah"));
        if (r.containsKey("jenjang"))
            s.setJenjang(kodeJenjang(str(r, "jenjang")));
        if (r.containsKey("alamat"))
            s.setAlamat(str(r, "alamat"));
        if (r.containsKey("namaKontak"))
            s.setNamaKontak(str(r, "namaKontak"));
        if (r.containsKey("teleponKontak"))
            s.setTeleponKontak(str(r, "teleponKontak"));
        if (s.getKebutuhanPorsiHarian() > s.getDapur().getKapasitasProduksiHarian())
            throw new IllegalStateException("Kebutuhan porsi melebihi kapasitas produksi dapur");
        s.setUpdatedAt(WaktuDistribusi.now());
        return dto(sekolahRepo.save(s));
    }

    private Sekolah getEntity(String id) {
        return sekolahRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Sekolah " + id + " tidak ditemukan"));
    }

    public SekolahResponseDTO get(String id) {
        return dto(getEntity(id), true);
    }

    public List<SekolahResponseDTO> list() {
        return sekolahRepo.findAll().stream().map(s -> dto(s, false)).toList();
    }

    public List<SekolahResponseDTO> list(String status, String jenjang, String dapurId, String query) {
        return sekolahRepo.findAll().stream()
                .filter(s -> status == null || status.equalsIgnoreCase(s.getStatus()))
                .filter(s -> jenjang == null || kodeJenjang(jenjang).equals(kodeJenjang(s.getJenjang())))
                .filter(s -> dapurId == null || dapurId.equals(s.getDapur().getId()))
                .filter(s -> query == null || s.getNamaSekolah().toLowerCase().contains(query.toLowerCase())
                        || s.getNpsn().contains(query))
                .map(s -> dto(s, false)).toList();
    }

    public SekolahResponseDTO deactivate(String id) {
        Sekolah s = getEntity(id);
        if ("NONAKTIF".equalsIgnoreCase(s.getStatus()))
            throw new IllegalStateException("Sekolah " + id + " sudah berstatus Nonaktif");
        if (pengirimanRepo.existsBySekolahIdAndStatusIn(id, List.of("DIJADWALKAN", "DALAM_PERJALANAN")))
            throw new IllegalStateException("Sekolah " + id
                    + " tidak dapat dinonaktifkan karena masih memiliki pengiriman Dijadwalkan atau Dalam Perjalanan");
        s.setStatus("NONAKTIF");
        s.setUpdatedAt(WaktuDistribusi.now());
        return dto(sekolahRepo.save(s));
    }

    private SekolahResponseDTO dto(Sekolah s) {
        return dto(s, false);
    }

    private SekolahResponseDTO dto(Sekolah s, boolean includeHistory) {
        List<PengirimanRingkasResponseDTO> history = includeHistory ? pengirimanRepo.findBySekolahId(s.getId()).stream()
                .sorted(Comparator.comparing((Pengiriman p) -> p.getJadwal().getTanggalDistribusi()).reversed())
                .map(p -> new PengirimanRingkasResponseDTO(p.getId(), s.getId(), s.getNamaSekolah(),
                        p.getJadwal().getTanggalDistribusi(), p.getKebutuhanPorsi(), p.getJumlahPorsiDikirim(),
                        p.getJumlahPorsiDiterima(), p.getStatus()))
                .toList() : List.of();
        return new SekolahResponseDTO(s.getId(), s.getDapur().getId(), s.getDapur().getNamaDapur(), s.getNpsn(),
                s.getNamaSekolah(), kodeJenjang(s.getJenjang()), s.getAlamat(), s.getKebutuhanPorsiHarian(), s.getNamaKontak(),
                s.getTeleponKontak(), s.getStatus(), WaktuDistribusi.wib(s.getCreatedAt()), WaktuDistribusi.wib(s.getUpdatedAt()), history);
    }

    private String str(Map<String, Object> r, String k) {
        Object v = r.get(k);
        if (v == null)
            throw new IllegalArgumentException(k + " wajib diisi");
        return v.toString();
    }
}
