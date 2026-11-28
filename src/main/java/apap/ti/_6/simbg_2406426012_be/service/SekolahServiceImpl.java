package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.*;
import apap.ti._6.simbg_2406426012_be.dto.response.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class SekolahServiceImpl implements SekolahService {
    private final SekolahRepository sekolahRepo;
    private final DapurRepository dapurRepo;
    private final PengirimanRepository pengirimanRepo;
    private final SekolahClient client;
    private final KunciSekolah kunci;

    public SekolahServiceImpl(SekolahRepository s, DapurRepository d, PengirimanRepository p, SekolahClient client,
            KunciSekolah kunci) {
        sekolahRepo = s;
        dapurRepo = d;
        pengirimanRepo = p;
        this.client = client;
        this.kunci = kunci;
    }

    private String dapurId(Sekolah sekolah) {
        return sekolah.getDapur() == null ? null : sekolah.getDapur().getId();
    }

    private Dapur dapur(String id) {
        Dapur dapur = dapurRepo.findForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Dapur " + id + " tidak ditemukan"));
        if (!"AKTIF".equals(dapur.getStatus())) {
            throw new IllegalStateException("Dapur nonaktif tidak dapat menerima penugasan sekolah");
        }
        return dapur;
    }

    public SekolahResponseDTO update(Map<String, Object> r) {
        kunci.aksesPenugasan();
        Sekolah s = getEntity(str(r, "id"));
        if (!AksesDistribusi.bolehSekolah(s)) {
            throw new AksesDistribusi.Terlarang();
        }
        if ("NONAKTIF".equals(s.getStatus())) {
            throw new IllegalStateException("Sekolah nonaktif tidak dapat dikonfigurasi");
        }
        if (r.containsKey("dapurId")) {
            AksesDistribusi.wajibDapur(str(r, "dapurId"));
        }
        if (r.containsKey("dapurId") && !str(r, "dapurId").equals(dapurId(s))) {
            if (pengirimanRepo.existsBySekolahIdAndStatusIn(s.getId(), List.of("DIJADWALKAN", "DALAM_PERJALANAN")))
                throw new IllegalStateException(
                        "Dapur tidak dapat diubah karena sekolah masih memiliki pengiriman Dijadwalkan atau Dalam Perjalanan");
            s.setDapur(dapur(str(r, "dapurId")));
        }
        if (r.containsKey("kebutuhanPorsiHarian")) {
            if (s.getDapur() != null) {
                dapurRepo.findForUpdate(s.getDapur().getId())
                        .orElseThrow(() -> new NoSuchElementException("Dapur tidak ditemukan"));
            }
            int n = Integer.parseInt(r.get("kebutuhanPorsiHarian").toString());
            if (n < 1)
                throw new IllegalArgumentException("Kebutuhan porsi harus lebih dari 0");
            s.setKebutuhanPorsiHarian(n);
        }
        if (r.containsKey("namaKontak"))
            s.setNamaKontak(str(r, "namaKontak"));
        if (r.containsKey("teleponKontak"))
            s.setTeleponKontak(str(r, "teleponKontak"));
        if (s.getDapur() != null && s.getKebutuhanPorsiHarian() != null
                && s.getKebutuhanPorsiHarian() > s.getDapur().getKapasitasProduksiHarian())
            throw new IllegalStateException("Kebutuhan porsi melebihi kapasitas produksi dapur");
        s.setUpdatedAt(WaktuDistribusi.now());
        return dto(sekolahRepo.save(s));
    }

    private Sekolah getEntity(String id) {
        return sekolahRepo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Sekolah " + id + " tidak ditemukan"));
    }

    @Transactional(readOnly = true)
    public SekolahResponseDTO get(String id) {
        Sekolah sekolah = getEntity(id);
        if (!AksesDistribusi.bolehSekolah(sekolah)) {
            throw new AksesDistribusi.Terlarang();
        }
        Integer penerimaAktif = null;
        var aktor = AksesDistribusi.aktorSaatIni();
        if (aktor == null || aktor.role() != AksesDistribusi.Role.OPERATOR_SEKOLAH) {
            try {
                var rekap = client.rekap(id);
                if (rekap != null) penerimaAktif = rekap.jumlahPenerimaAktif();
            } catch (ResponseStatusException e) {
                if (!HttpStatus.SERVICE_UNAVAILABLE.equals(e.getStatusCode())) throw e;
            }
        }
        return dto(sekolah, true, penerimaAktif);
    }

    @Transactional(readOnly = true)
    public List<PemetaanSekolahResponseDTO> pemetaan(String dapurId, String sekolahId) {
        return sekolahRepo.pemetaan(dapurId, sekolahId);
    }

    @Transactional(readOnly = true)
    public RekapPenerimaResponseDTO rekapPenerima(String sekolahId) {
        Sekolah sekolah = getEntity(sekolahId);
        if (!AksesDistribusi.bolehSekolah(sekolah)) throw new AksesDistribusi.Terlarang();
        return client.rekap(sekolahId);
    }

    @Transactional(readOnly = true)
    public PengirimanAktif pengirimanAktif(String sekolahId) {
        List<String> aktif = pengirimanRepo.statusPengirimanAktif(sekolahId);
        return new PengirimanAktif(aktif.size(), aktif.contains("DIJADWALKAN"), aktif.contains("DALAM_PERJALANAN"));
    }

    public List<SekolahResponseDTO> list(String status, String jenjang, String dapurId, String query,
            Penugasan penugasan) {
        JenjangSekolah kode = jenjang == null ? null : JenjangSekolah.wajib(jenjang);
        if (dapurId != null && !dapurId.isBlank()) {
            AksesDistribusi.wajibDapur(dapurId);
        }
        return sekolahRepo.findAll().stream()
                .filter(AksesDistribusi::bolehSekolah)
                .filter(s -> status == null || status.equalsIgnoreCase(s.getStatus()))
                .filter(s -> kode == null || kode == JenjangSekolah.dari(s.getJenjang()))
                .filter(s -> dapurId == null || dapurId.equals(dapurId(s)))
                .filter(s -> penugasan == null
                        || (penugasan == Penugasan.SUDAH_DITUGASKAN) == (s.getDapur() != null))
                .filter(s -> query == null || s.getNamaSekolah().toLowerCase().contains(query.toLowerCase())
                        || s.getNpsn().contains(query))
                .map(this::dto).toList();
    }

    private SekolahResponseDTO dto(Sekolah s) {
        return dto(s, false, null);
    }

    private SekolahResponseDTO dto(Sekolah s, boolean includeHistory, Integer penerimaAktif) {
        List<PengirimanRingkasResponseDTO> history = includeHistory ? pengirimanRepo.findBySekolahId(s.getId()).stream()
                .sorted(Comparator.comparing((Pengiriman p) -> p.getJadwal().getTanggalDistribusi()).reversed())
                .map(p -> new PengirimanRingkasResponseDTO(p.getId(), s.getId(), s.getNamaSekolah(),
                        p.getJadwal().getTanggalDistribusi(), p.getKebutuhanPorsi(), p.getJumlahPorsiDikirim(),
                        p.getJumlahPorsiDiterima(), p.getStatus(), p.getMenuSiklusId()))
                .toList() : List.of();
        String namaDapur = s.getDapur() == null ? null : s.getDapur().getNamaDapur();
        Integer kebutuhan = s.getKebutuhanPorsiHarian();
        Integer selisih = kebutuhan == null || penerimaAktif == null ? null : kebutuhan - penerimaAktif;
        return new SekolahResponseDTO(s.getId(), dapurId(s), namaDapur, s.getNpsn(),
                s.getNamaSekolah(), JenjangSekolah.dari(s.getJenjang()), s.getAlamat(), kebutuhan, s.getNamaKontak(),
                s.getTeleponKontak(), s.getStatus(), WaktuDistribusi.wib(s.getCreatedAt()), WaktuDistribusi.wib(s.getUpdatedAt()),
                history, penerimaAktif, selisih, penerimaAktif != null, selisih != null && selisih < 0);
    }

    private String str(Map<String, Object> r, String k) {
        Object v = r.get(k);
        if (v == null)
            throw new IllegalArgumentException(k + " wajib diisi");
        return v.toString();
    }
}
