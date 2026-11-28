package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.OffsetDateTime;

public record RiwayatStatusResponseDTO(String id, String statusSebelumnya, String statusBaru,
        OffsetDateTime tanggalPerubahan, String keterangan, OffsetDateTime createdAt, String dilakukanOleh,
        String namaPelaku) {
}
