package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.dto.response.BeritaAcaraResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.PengirimanInternalResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.RealisasiPorsiResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.RealisasiPorsiResponseDTO.GroupBy;
import apap.ti._6.simbg_2406426012_be.model.JadwalDistribusi;
import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import apap.ti._6.simbg_2406426012_be.repository.JadwalDistribusiRepository;
import apap.ti._6.simbg_2406426012_be.repository.PengirimanRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LaporanDistribusiService {
    private final JadwalDistribusiRepository jadwalRepository;
    private final PengirimanRepository pengirimanRepository;

    public LaporanDistribusiService(JadwalDistribusiRepository jadwalRepository,
            PengirimanRepository pengirimanRepository) {
        this.jadwalRepository = jadwalRepository;
        this.pengirimanRepository = pengirimanRepository;
    }

    public BeritaAcaraResponseDTO beritaAcara(String jadwalId) {
        JadwalDistribusi jadwal = jadwalRepository.findById(jadwalId)
                .orElseThrow(() -> new NoSuchElementException("Jadwal " + jadwalId + " tidak ditemukan"));
        if (!"SELESAI".equals(jadwal.getStatus())) {
            throw new IllegalStateException("Berita acara hanya tersedia untuk jadwal Selesai");
        }

        List<Pengiriman> pengiriman = pengirimanRepository.findByJadwalIdAndStatusNot(jadwalId, "DIBATALKAN")
                .stream().sorted(Comparator.comparing(Pengiriman::getId)).toList();
        List<BeritaAcaraResponseDTO.Item> items = pengiriman.stream().map(p -> new BeritaAcaraResponseDTO.Item(
                p.getId(), p.getSekolah().getId(), p.getSekolah().getNamaSekolah(), p.getJumlahPorsiDikirim(),
                PorsiDistribusi.diterima(p), PorsiDistribusi.terbuang(p), p.getStatus(),
                WaktuDistribusi.wib(p.getWaktuBerangkat()), WaktuDistribusi.wib(p.getWaktuDiterima()),
                p.getNamaPenerimaSekolah())).toList();
        var total = PorsiDistribusi.total(pengiriman);

        return new BeritaAcaraResponseDTO(jadwal.getId(), jadwal.getDapur().getId(), jadwal.getDapur().getNamaDapur(),
                jadwal.getTanggalDistribusi(), jadwal.getStatus(), jadwal.getTotalPorsiTersedia(),
                jadwal.getTotalPorsiDialokasikan(), total.porsiDikirim(), total.porsiDiterima(), total.porsiTerbuang(),
                items);
    }

    public PengirimanInternalResponseDTO detailPengiriman(String id) {
        Pengiriman p = pengirimanRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Pengiriman " + id + " tidak ditemukan"));
        JadwalDistribusi jadwal = p.getJadwal();
        boolean statusAkhir = PorsiDistribusi.STATUS_AKHIR.contains(p.getStatus());
        return new PengirimanInternalResponseDTO(p.getId(), jadwal.getId(), jadwal.getDapur().getId(),
                p.getSekolah().getId(), jadwal.getTanggalDistribusi(), p.getStatus(), p.getJumlahPorsiDikirim(),
                statusAkhir ? PorsiDistribusi.diterima(p) : null, statusAkhir ? PorsiDistribusi.terbuang(p) : null);
    }

    public RealisasiPorsiResponseDTO realisasi(LocalDate dari, LocalDate sampai, String dapurId, String sekolahId,
            GroupBy groupBy) {
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            throw new IllegalArgumentException("Tanggal dari tidak boleh setelah tanggal sampai");
        }

        List<Pengiriman> pengiriman = pengirimanRepository.findAll((root, query, cb) -> {
            var jadwal = root.join("jadwal");
            var tanggal = jadwal.<LocalDate>get("tanggalDistribusi");
            List<Predicate> filter = new ArrayList<>();
            filter.add(root.get("status").in(PorsiDistribusi.STATUS_AKHIR));
            if (dari != null) {
                filter.add(cb.greaterThanOrEqualTo(tanggal, dari));
            }
            if (sampai != null) {
                filter.add(cb.lessThanOrEqualTo(tanggal, sampai));
            }
            if (dapurId != null) {
                filter.add(cb.equal(jadwal.get("dapur").get("id"), dapurId));
            }
            if (sekolahId != null) {
                filter.add(cb.equal(root.get("sekolah").get("id"), sekolahId));
            }
            return cb.and(filter.toArray(Predicate[]::new));
        });

        var total = PorsiDistribusi.total(pengiriman);
        List<RealisasiPorsiResponseDTO.Kelompok> kelompok = groupBy == null
                ? List.of()
                : pengiriman.stream()
                        .collect(Collectors.groupingBy(p -> groupKey(p, groupBy), TreeMap::new, Collectors.toList()))
                        .entrySet().stream().map(entry -> {
                            var subtotal = PorsiDistribusi.total(entry.getValue());
                            return new RealisasiPorsiResponseDTO.Kelompok(entry.getKey(), subtotal.porsiDikirim(),
                                    subtotal.porsiDiterima(), subtotal.porsiTerbuang());
                        }).toList();
        return new RealisasiPorsiResponseDTO(total.porsiDikirim(), total.porsiDiterima(), total.porsiTerbuang(), kelompok);
    }

    private String groupKey(Pengiriman pengiriman, GroupBy groupBy) {
        return switch (groupBy) {
            case SEKOLAH -> pengiriman.getSekolah().getId();
            case DAPUR -> pengiriman.getJadwal().getDapur().getId();
            case BULAN -> YearMonth.from(pengiriman.getJadwal().getTanggalDistribusi()).toString();
        };
    }
}
