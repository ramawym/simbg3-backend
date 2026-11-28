package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.dto.response.AuditRiwayatResponseDTO;
import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman.Sumber;
import apap.ti._6.simbg_2406426012_be.repository.RiwayatStatusPengirimanRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AuditRiwayatService {
    private final RiwayatStatusPengirimanRepository repository;

    public AuditRiwayatService(RiwayatStatusPengirimanRepository repository) {
        this.repository = repository;
    }

    public AuditRiwayatResponseDTO list(String pengirimanId, String statusBaru, String diubahOleh, Sumber sumber,
            String dari, String sampai, int page, int size, String dapurId) {
        OffsetDateTime awal = batas(dari, false);
        boolean akhirEksklusif = tanggalSaja(sampai);
        OffsetDateTime akhir = batas(sampai, akhirEksklusif);
        if (awal != null && akhir != null && (awal.isAfter(akhir) || (akhirEksklusif && awal.isEqual(akhir)))) {
            throw new IllegalArgumentException("Tanggal dari tidak boleh setelah tanggal sampai");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page minimal 0 dan size antara 1 dan 100");
        }
        var pagination = PageRequest.of(page, size, Sort.by(Sort.Order.desc("tanggalPerubahan"), Sort.Order.desc("id")));
        var result = repository.findAll((root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            var waktu = root.<OffsetDateTime>get("tanggalPerubahan");
            if (dapurId != null) {
                filters.add(cb.equal(root.get("pengiriman").get("jadwal").get("dapur").get("id"), dapurId));
            }
            if (pengirimanId != null) filters.add(cb.equal(root.get("pengiriman").get("id"), pengirimanId));
            if (statusBaru != null) filters.add(cb.equal(root.get("statusBaru"), statusBaru));
            if (diubahOleh != null) filters.add(cb.equal(root.get("diubahOleh"), diubahOleh));
            if (sumber != null) filters.add(cb.equal(root.get("sumber"), sumber));
            if (awal != null) filters.add(cb.greaterThanOrEqualTo(waktu, awal));
            if (akhir != null) {
                filters.add(akhirEksklusif ? cb.lessThan(waktu, akhir) : cb.lessThanOrEqualTo(waktu, akhir));
            }
            return cb.and(filters.toArray(Predicate[]::new));
        }, pagination);
        var items = result.getContent().stream().map(h -> {
            var p = h.getPengiriman();
            var sekolah = p.getSekolah();
            var dapur = p.getJadwal().getDapur();
            return new AuditRiwayatResponseDTO.Item(h.getId(), p.getId(), sekolah.getId(), sekolah.getNamaSekolah(),
                    dapur.getId(), dapur.getNamaDapur(), h.getStatusSebelumnya(), h.getStatusBaru(),
                    WaktuDistribusi.wib(h.getTanggalPerubahan()), h.getDiubahOleh(), h.getPeranPengubah(),
                    h.getNamaPelaku(), h.getSumber(), h.getKeterangan());
        }).toList();
        return new AuditRiwayatResponseDTO(items, page, size, result.getTotalElements(), result.getTotalPages());
    }

    private boolean tanggalSaja(String nilai) {
        return nilai != null && nilai.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    }

    private OffsetDateTime batas(String nilai, boolean hariBerikutnya) {
        if (nilai == null) return null;
        if (!tanggalSaja(nilai)) return OffsetDateTime.parse(nilai);
        LocalDate date = LocalDate.parse(nilai);
        return (hariBerikutnya ? date.plusDays(1) : date).atStartOfDay().atOffset(ZoneOffset.ofHours(7));
    }
}
