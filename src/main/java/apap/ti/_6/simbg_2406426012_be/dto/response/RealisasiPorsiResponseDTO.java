package apap.ti._6.simbg_2406426012_be.dto.response;

import java.util.List;

public record RealisasiPorsiResponseDTO(
        long porsiDikirim, long porsiDiterima, long porsiTerbuang, List<Kelompok> kelompok) {
    public enum GroupBy { SEKOLAH, DAPUR, BULAN }

    public record Kelompok(String key, long porsiDikirim, long porsiDiterima, long porsiTerbuang) {
    }
}
