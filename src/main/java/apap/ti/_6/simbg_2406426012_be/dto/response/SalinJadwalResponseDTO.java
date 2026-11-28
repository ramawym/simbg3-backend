package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.LocalDate;
import java.util.List;

public record SalinJadwalResponseDTO(String jadwalId, LocalDate tanggalDistribusi, String status,
        int totalPorsiTersedia, int totalPorsiDialokasikan, List<Item> pengiriman, List<Dilewati> dilewati) {
    public record Item(String id, String sekolahId, int jumlahPorsiDikirim) {}

    public record Dilewati(String sekolahId, String alasan) {}
}
