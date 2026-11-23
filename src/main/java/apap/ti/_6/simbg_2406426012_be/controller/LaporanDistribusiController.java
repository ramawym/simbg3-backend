package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.LaporanDistribusiService;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Profile("mbg3-local")
@RestController
public class LaporanDistribusiController {
    private final LaporanDistribusiService laporan;

    public LaporanDistribusiController(LaporanDistribusiService laporan) {
        this.laporan = laporan;
    }

    @GetMapping("/api/jadwal/{id}/berita-acara")
    public BaseResponseDTO<?> beritaAcara(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", laporan.beritaAcara(id));
    }

    @GetMapping("/api/laporan/realisasi")
    public BaseResponseDTO<?> realisasi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dari,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sampai,
            @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String sekolahId) {
        return BaseResponseDTO.of(200, "Success", laporan.realisasi(dari, sampai, dapurId, sekolahId, null));
    }
}
