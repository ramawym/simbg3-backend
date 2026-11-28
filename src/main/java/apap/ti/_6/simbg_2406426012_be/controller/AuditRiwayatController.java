package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman.Sumber;
import apap.ti._6.simbg_2406426012_be.service.AuditRiwayatService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuditRiwayatController {
    private final AuditRiwayatService audit;
    private final AksesDistribusi akses;

    public AuditRiwayatController(AuditRiwayatService audit, AksesDistribusi akses) {
        this.audit = audit;
        this.akses = akses;
    }

    @GetMapping("/api/riwayat")
    public BaseResponseDTO<?> list(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestParam(required = false) String pengirimanId,
            @RequestParam(required = false) String statusBaru,
            @RequestParam(required = false) String dilakukanOleh,
            @RequestParam(required = false) String diubahOleh,
            @RequestParam(required = false) Sumber sumber,
            @RequestParam(required = false) String dari,
            @RequestParam(required = false) String sampai,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        String pelaku = dilakukanOleh == null ? diubahOleh : dilakukanOleh;
        return BaseResponseDTO.of(200, "Success", audit.list(pengirimanId, statusBaru, pelaku, sumber,
                dari, sampai, page, size, akses.cakupanLaporan(token, null)));
    }
}
