package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.LocalDate;

public record PengirimanRingkasResponseDTO(String id, String sekolahId, String namaSekolah, LocalDate tanggalDistribusi,
        Integer kebutuhanPorsi, Integer jumlahPorsiDikirim, Integer jumlahPorsiDiterima, String status,
        String menuSiklusId) {
}
