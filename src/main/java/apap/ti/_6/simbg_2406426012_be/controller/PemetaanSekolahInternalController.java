package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.InternalApiKey;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.PemetaanSekolahResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.SekolahService;
import apap.ti._6.simbg_2406426012_be.service.SekolahService.PengirimanAktif;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PemetaanSekolahInternalController {
    private final InternalApiKey apiKey;
    private final SekolahService sekolah;

    public PemetaanSekolahInternalController(InternalApiKey apiKey, SekolahService sekolah) {
        this.apiKey = apiKey;
        this.sekolah = sekolah;
    }

    @GetMapping("/api/internal/pemetaan-sekolah")
    public BaseResponseDTO<List<PemetaanSekolahResponseDTO>> list(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key,
            @RequestParam(required = false) String dapurId, @RequestParam(required = false) String sekolahId) {
        apiKey.requireValid(key);
        return BaseResponseDTO.of(200, "Success", sekolah.pemetaan(dapurId, sekolahId));
    }

    @GetMapping("/api/internal/sekolah/{sekolahId}/pengiriman-aktif")
    public BaseResponseDTO<PengirimanAktif> pengirimanAktif(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key,
            @PathVariable String sekolahId) {
        apiKey.requireValid(key);
        return BaseResponseDTO.of(200, "Success", sekolah.pengirimanAktif(sekolahId));
    }
}
