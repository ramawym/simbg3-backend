package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record AntrianKonfirmasiResponseDTO(String message, List<Item> items) {
    public record Item(String id, String sekolah, String dapur, String kurir, Integer jumlahPorsiDikirim,
            OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba, long sisaMenit, boolean perluPerhatian,
            boolean terlambat, String pesan) {
    }
}
