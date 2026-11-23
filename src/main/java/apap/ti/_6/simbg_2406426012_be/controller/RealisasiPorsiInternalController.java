package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.RealisasiPorsiResponseDTO.GroupBy;
import apap.ti._6.simbg_2406426012_be.service.LaporanDistribusiService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;

@RestController
public class RealisasiPorsiInternalController {
    private final LaporanDistribusiService laporan;
    private final String apiKey;

    public RealisasiPorsiInternalController(LaporanDistribusiService laporan, @Value("${API_KEY:}") String apiKey) {
        this.laporan = laporan;
        this.apiKey = apiKey;
    }

    @GetMapping("/api/internal/realisasi-porsi")
    public ResponseEntity<BaseResponseDTO<?>> realisasi(
            @RequestHeader(name = "X-API-KEY", required = false) String key,
            @RequestParam(required = false) String dari,
            @RequestParam(required = false) String sampai,
            @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String sekolahId,
            @RequestParam(required = false) String groupBy) {
        if (apiKey.isBlank() || key == null || !MessageDigest.isEqual(apiKey.getBytes(StandardCharsets.UTF_8),
                key.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(401).body(BaseResponseDTO.of(401, "Unauthorized", null));
        }
        LocalDate awal = dari == null ? null : LocalDate.parse(dari);
        LocalDate akhir = sampai == null ? null : LocalDate.parse(sampai);
        GroupBy pengelompokan = groupBy == null ? null : GroupBy.valueOf(groupBy);
        return ResponseEntity.ok(BaseResponseDTO.of(200, "Success",
                laporan.realisasi(awal, akhir, dapurId, sekolahId, pengelompokan)));
    }
}
