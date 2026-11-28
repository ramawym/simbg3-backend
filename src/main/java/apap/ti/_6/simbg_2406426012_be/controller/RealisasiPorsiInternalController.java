package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.InternalApiKey;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.PengirimanInternalResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.RealisasiPorsiResponseDTO.GroupBy;
import apap.ti._6.simbg_2406426012_be.service.LaporanDistribusiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
public class RealisasiPorsiInternalController {
    private final LaporanDistribusiService laporan;
    private final InternalApiKey apiKey;

    public RealisasiPorsiInternalController(LaporanDistribusiService laporan, InternalApiKey apiKey) {
        this.laporan = laporan;
        this.apiKey = apiKey;
    }

    @GetMapping("/api/internal/realisasi-porsi")
    public BaseResponseDTO<?> realisasi(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key,
            @RequestParam(required = false) String dari,
            @RequestParam(required = false) String sampai,
            @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String sekolahId,
            @RequestParam(required = false) String groupBy) {
        apiKey.requireValid(key);
        LocalDate awal = dari == null ? null : LocalDate.parse(dari);
        LocalDate akhir = sampai == null ? null : LocalDate.parse(sampai);
        GroupBy pengelompokan = groupBy == null ? null : GroupBy.valueOf(groupBy);
        return BaseResponseDTO.of(200, "Success", laporan.realisasi(awal, akhir, dapurId, sekolahId, pengelompokan));
    }

    @GetMapping("/api/internal/pengiriman/{id}")
    public BaseResponseDTO<?> detailPengiriman(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key, @PathVariable String id) {
        apiKey.requireValid(key);
        return BaseResponseDTO.of(200, "Success", laporan.detailPengiriman(id));
    }

    @GetMapping("/api/internal/pengiriman")
    public BaseResponseDTO<List<PengirimanInternalResponseDTO>> listPengiriman(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key,
            @RequestParam(required = false) String sekolahId) {
        apiKey.requireValid(key);
        if (sekolahId == null || sekolahId.isBlank()) {
            throw new IllegalArgumentException("sekolahId wajib diisi");
        }
        return BaseResponseDTO.of(200, "Success", laporan.listPengiriman(sekolahId));
    }
}
