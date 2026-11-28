package apap.ti._6.simbg_2406426012_be.dto.response;

import apap.ti._6.simbg_2406426012_be.model.JenjangSekolah;
import java.time.OffsetDateTime;
import java.util.List;

public record SekolahResponseDTO(String id, String dapurId, String namaDapur, String npsn, String namaSekolah,
        JenjangSekolah jenjang, String alamat, Integer kebutuhanPorsiHarian, String namaKontak, String teleponKontak,
        String status, OffsetDateTime createdAt, OffsetDateTime updatedAt,
        List<PengirimanRingkasResponseDTO> pengiriman, Integer penerimaAktifMbg2, Integer selisihKebutuhan,
        boolean penerimaAktifTersedia, boolean peringatan) {
}
