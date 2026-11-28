package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.dto.request.DapurRequestDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.DapurResponseDTO;
import apap.ti._6.simbg_2406426012_be.model.Dapur;
import apap.ti._6.simbg_2406426012_be.repository.DapurRepository;
import apap.ti._6.simbg_2406426012_be.repository.JadwalDistribusiRepository;
import apap.ti._6.simbg_2406426012_be.repository.PengirimanRepository;
import apap.ti._6.simbg_2406426012_be.repository.SekolahRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class DapurServiceImpl implements DapurService {
    private static final List<String> JADWAL_AKTIF = List.of("DRAF", "FINAL");
    private final DapurRepository repository;
    private final JadwalDistribusiRepository jadwal;
    private final PengirimanRepository pengiriman;
    private final SekolahRepository sekolah;
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher events;

    public DapurServiceImpl(DapurRepository repository, JadwalDistribusiRepository jadwal,
            PengirimanRepository pengiriman, SekolahRepository sekolah, JdbcTemplate jdbc,
            ApplicationEventPublisher events) {
        this.repository = repository;
        this.jadwal = jadwal;
        this.pengiriman = pengiriman;
        this.sekolah = sekolah;
        this.jdbc = jdbc;
        this.events = events;
    }

    public List<DapurResponseDTO> findAll() {
        return repository.findAll().stream().sorted(Comparator.comparing(Dapur::getId)).map(this::dto).toList();
    }

    public List<DapurResponseDTO> findUpdatedAfter(OffsetDateTime updatedSince) {
        return repository.findByUpdatedAtAfterOrderByIdAsc(updatedSince).stream().map(this::dto).toList();
    }

    public DapurResponseDTO get(String id) {
        return dto(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional
    public DapurResponseDTO create(DapurRequestDTO r) {
        String id;
        do {
            long number = jdbc.queryForObject("select nextval('dapur_id_seq')", Long.class);
            id = "DPR%04d".formatted(number);
        } while (repository.existsById(id));
        var now = WaktuDistribusi.now();
        return catatPerubahan(repository.save(new Dapur(id, r.namaDapur().strip(), r.alamat().strip(), r.wilayah().strip(),
                r.kapasitasProduksiHarian(), r.namaPenanggungJawab().strip(), r.telepon().strip(), now, now, "AKTIF")));
    }

    @Transactional
    public DapurResponseDTO update(DapurRequestDTO r) {
        if (r.id() == null || r.id().isBlank()) {
            throw new IllegalArgumentException("ID dapur wajib diisi");
        }
        Dapur dapur = repository.findForUpdate(r.id()).orElseThrow(() -> notFound(r.id()));
        int kapasitas = r.kapasitasProduksiHarian();
        if (kapasitas < dapur.getKapasitasProduksiHarian()) {
            boolean diBawahJadwal = jadwal.findByDapurIdAndStatusIn(dapur.getId(), JADWAL_AKTIF).stream()
                    .anyMatch(j -> j.getTotalPorsiTersedia() > kapasitas);
            boolean diBawahSekolah = sekolah.findByDapurId(dapur.getId()).stream()
                    .anyMatch(s -> s.getKebutuhanPorsiHarian() != null && s.getKebutuhanPorsiHarian() > kapasitas);
            if (diBawahJadwal || diBawahSekolah) {
                throw new IllegalStateException("Kapasitas tidak boleh kurang dari porsi jadwal aktif atau kebutuhan sekolah");
            }
        }
        dapur.setNamaDapur(r.namaDapur().strip());
        dapur.setAlamat(r.alamat().strip());
        dapur.setWilayah(r.wilayah().strip());
        dapur.setKapasitasProduksiHarian(kapasitas);
        dapur.setNamaPenanggungJawab(r.namaPenanggungJawab().strip());
        dapur.setTelepon(r.telepon().strip());
        dapur.setUpdatedAt(WaktuDistribusi.now());
        return catatPerubahan(dapur);
    }

    @Transactional
    public DapurResponseDTO deactivate(String id) {
        Dapur dapur = repository.findForUpdate(id).orElseThrow(() -> notFound(id));
        if ("NONAKTIF".equals(dapur.getStatus())) {
            return dto(dapur);
        }
        if (!jadwal.findByDapurIdAndStatusIn(id, JADWAL_AKTIF).isEmpty()
                || pengiriman.existsByJadwal_Dapur_IdAndStatusIn(id, List.of("DIJADWALKAN", "DALAM_PERJALANAN"))) {
            throw new IllegalStateException("Dapur masih memiliki jadwal atau pengiriman aktif");
        }
        dapur.setStatus("NONAKTIF");
        dapur.setUpdatedAt(WaktuDistribusi.now());
        return catatPerubahan(dapur);
    }

    private DapurResponseDTO catatPerubahan(Dapur dapur) {
        DapurResponseDTO data = dto(dapur);
        events.publishEvent(new NotifikasiDapurMbg4.DapurBerubah(data));
        return data;
    }

    private NoSuchElementException notFound(String id) {
        return new NoSuchElementException("Dapur " + id + " tidak ditemukan");
    }

    private DapurResponseDTO dto(Dapur d) {
        return new DapurResponseDTO(d.getId(), d.getNamaDapur(), d.getAlamat(), d.getWilayah(),
                d.getKapasitasProduksiHarian(), d.getNamaPenanggungJawab(), d.getTelepon(), d.getStatus(),
                WaktuDistribusi.wib(d.getCreatedAt()), WaktuDistribusi.wib(d.getUpdatedAt()));
    }
}
