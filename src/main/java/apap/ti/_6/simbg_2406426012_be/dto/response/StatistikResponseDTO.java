package apap.ti._6.simbg_2406426012_be.dto.response;

import java.util.List;

public record StatistikResponseDTO(String period, int year, List<PeriodeDTO> data) {
    public record PeriodeDTO(int periode, long diterima, long diterimaSebagian, long ditolak, long kedaluwarsa,
            long gagal, long totalPorsiDikirim, long totalPorsiDiterima, long totalPorsiTerbuang) {
    }
}
