package apap.ti._6.simbg_2406426012_be.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record PengirimanResponseDTO(String id, String jadwalId, String sekolahId, String kurirId,
        Integer kebutuhanPorsi, Integer jumlahPorsiDikirim, String status, @JsonInclude(JsonInclude.Include.NON_NULL) String kodeKonfirmasi,
        OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba, Integer jumlahPorsiDiterima,
        String kondisiPenerimaan, String namaPenerimaSekolah, String catatanPenerimaan, OffsetDateTime createdAt,
        OffsetDateTime updatedAt, List<RiwayatStatusResponseDTO> riwayat,
        OffsetDateTime waktuDiterima, Integer porsiTerbuang, Long lamaPerjalananMenit,
        String dapurId, String namaDapur, String namaSekolah, LocalDate tanggalDistribusi, String statusJadwal,
        String alamatSekolah, String namaKontak, String teleponKontak, String namaKurir, String platNomor,
        String menuSiklusId, boolean sekolahNonaktif) {
}
