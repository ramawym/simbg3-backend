package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.LocalDate;
import java.util.List;

public record LaporanRealisasiResponseDTO(LocalDate dari, LocalDate sampai, int totalPengiriman, long porsiDikirim,
        long porsiDiterima, long porsiTerbuang, List<Item> items) {
    public record Item(String sekolahId, String namaSekolah, int jumlahPengiriman, long porsiDikirim,
            long porsiDiterima, long porsiTerbuang) {}
}
