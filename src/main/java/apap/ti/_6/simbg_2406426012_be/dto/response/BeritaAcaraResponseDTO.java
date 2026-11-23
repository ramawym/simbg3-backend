package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record BeritaAcaraResponseDTO(
        String jadwalId, String dapurId, String namaDapur, LocalDate tanggalDistribusi, String status,
        int totalPorsiTersedia, int totalPorsiDialokasikan, long porsiDikirim, long porsiDiterima,
        long porsiTerbuang, List<Item> pengiriman) {
    public record Item(
            String pengirimanId, String sekolahId, String namaSekolah, int jumlahPorsiDikirim,
            int jumlahPorsiDiterima, int porsiTerbuang, String status, OffsetDateTime waktuBerangkat,
            OffsetDateTime waktuDiterima, String namaPenerimaSekolah) {
    }
}
