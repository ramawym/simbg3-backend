package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.LocalDate;

public record PengirimanInternalResponseDTO(String id, String jadwalId, String dapurId, String sekolahId,
        LocalDate tanggalDistribusi, String status, int jumlahPorsiDikirim, Integer jumlahPorsiDiterima,
        Integer porsiTerbuang) {}
