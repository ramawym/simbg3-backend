package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman.Sumber;
import apap.ti._6.simbg_2406426012_be.service.AuditRiwayatService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Profile("mbg3-local")
@RestController
public class AuditRiwayatLocalController {
    private final AuditRiwayatService audit;

    public AuditRiwayatLocalController(AuditRiwayatService audit) {
        this.audit = audit;
    }

    @GetMapping("/api/riwayat")
    public BaseResponseDTO<?> list(
            @RequestParam(required = false) String pengirimanId,
            @RequestParam(required = false) String statusBaru,
            @RequestParam(required = false) String diubahOleh,
            @RequestParam(required = false) Sumber sumber,
            @RequestParam(required = false) String dari,
            @RequestParam(required = false) String sampai,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return BaseResponseDTO.of(200, "Success", audit.list(pengirimanId, statusBaru, diubahOleh, sumber,
                dari, sampai, page, size));
    }
}
