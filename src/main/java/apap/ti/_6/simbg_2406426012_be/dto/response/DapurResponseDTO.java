package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.OffsetDateTime;

public record DapurResponseDTO(String id, String namaDapur, String alamat, String wilayah,
        Integer kapasitasProduksiHarian, String namaPenanggungJawab, String telepon,
        String status, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
}
