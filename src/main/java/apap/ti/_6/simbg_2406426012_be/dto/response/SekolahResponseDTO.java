package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record SekolahResponseDTO(String id, String dapurId, String namaDapur, String npsn, String namaSekolah,
        String jenjang, String alamat, Integer kebutuhanPorsiHarian, String namaKontak, String teleponKontak,
        String status, OffsetDateTime createdAt, OffsetDateTime updatedAt,
        List<PengirimanRingkasResponseDTO> pengiriman) {
}
