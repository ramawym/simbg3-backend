package apap.ti._6.simbg_2406426012_be.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RekapPenerimaResponseDTO(String sekolahId, Integer jumlahPenerimaAktif,
        Map<String, Integer> kondisiKhusus) {}
