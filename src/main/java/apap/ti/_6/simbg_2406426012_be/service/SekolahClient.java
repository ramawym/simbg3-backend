package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.response.RekapPenerimaResponseDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public interface SekolahClient {
    boolean configured();

    List<SekolahMbg2> fetch(OffsetDateTime updatedSince);

    RekapPenerimaResponseDTO rekap(String sekolahId);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SekolahMbg2(String id, String npsn, String namaSekolah, String jenjang, String alamat,
            String statusMitra, String operatorSekolahId, OffsetDateTime updatedAt,
            String jalan, String desa, String kecamatan, String kota, String provinsi) {
        String alamatLengkap() {
            if (jalan == null && alamat != null && !alamat.isBlank()) return alamat;
            return Stream.of(jalan, desa, kecamatan, kota, provinsi)
                    .filter(Objects::nonNull).map(String::strip).filter(part -> !part.isEmpty())
                    .collect(Collectors.joining(", "));
        }
    }
}
