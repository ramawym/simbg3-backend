package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record PengirimanResponseDTO(String id, String jadwalId, String sekolahId, String kurirId,
        Integer kebutuhanPorsi, Integer jumlahPorsiDikirim, String status, String kodeKonfirmasi,
        OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba, Integer jumlahPorsiDiterima,
        String kondisiPenerimaan, String namaPenerimaSekolah, String catatanPenerimaan, OffsetDateTime createdAt,
        OffsetDateTime updatedAt, List<RiwayatStatusResponseDTO> riwayat,
        OffsetDateTime waktuDiterima, Integer porsiTerbuang, Long lamaPerjalananMenit) {
}
