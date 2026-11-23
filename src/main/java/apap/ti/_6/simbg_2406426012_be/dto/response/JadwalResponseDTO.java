package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.*;
import java.util.List;

public record JadwalResponseDTO(String id, String dapurId, String namaDapur, LocalDate tanggalDistribusi,
        Integer totalPorsiTersedia, Integer totalPorsiDialokasikan, Integer sisaPorsi, String status,
        String alasanPembatalan, OffsetDateTime createdAt, OffsetDateTime updatedAt,
        List<PengirimanRingkasResponseDTO> pengiriman, long jumlahSekolahTeralokasi,
        List<SekolahBelumDialokasikan> sekolahBelumDialokasikan) {
    public record SekolahBelumDialokasikan(String id, String namaSekolah) {}
}
