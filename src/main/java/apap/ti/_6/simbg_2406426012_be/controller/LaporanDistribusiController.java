package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.LaporanDistribusiService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
public class LaporanDistribusiController {
    private final LaporanDistribusiService laporan;
    private final AksesDistribusi akses;

    public LaporanDistribusiController(LaporanDistribusiService laporan, AksesDistribusi akses) {
        this.laporan = laporan;
        this.akses = akses;
    }

    @GetMapping("/api/jadwal/{id}/berita-acara")
    public BaseResponseDTO<?> beritaAcara(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token, @PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", laporan.beritaAcara(id, akses.cakupanLaporan(token, null)));
    }

    @GetMapping("/api/laporan/realisasi")
    public BaseResponseDTO<?> realisasi(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dari,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sampai,
            @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String sekolahId) {
        return BaseResponseDTO.of(200, "Success",
                laporan.laporanRealisasi(dari, sampai, akses.cakupanLaporan(token, dapurId), sekolahId));
    }
}
