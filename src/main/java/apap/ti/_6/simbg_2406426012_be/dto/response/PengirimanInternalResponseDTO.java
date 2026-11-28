package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record PengirimanInternalResponseDTO(String id, String jadwalId, String dapurId, String sekolahId,
        LocalDate tanggalDistribusi, String status, int jumlahPorsiDikirim, Integer jumlahPorsiDiterima,
        Integer porsiTerbuang, String namaDapur, boolean sudahSampai, OffsetDateTime waktuDiterima,
        String menuSiklusId) {}
