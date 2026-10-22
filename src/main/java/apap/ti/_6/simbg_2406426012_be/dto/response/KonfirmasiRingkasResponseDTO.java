package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.OffsetDateTime;

public record KonfirmasiRingkasResponseDTO(String id, String sekolah, String dapur, String kurir,
        Integer jumlahPorsiDikirim, OffsetDateTime waktuBerangkat, OffsetDateTime batasWaktuTiba) {
}
