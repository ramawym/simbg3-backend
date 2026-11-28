package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesRole;
import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Role.*;
import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.bolehDapur;
import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.wajibDapur;

import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.*;
import org.springframework.web.bind.annotation.*;

@RestController
@AksesRole({ADMIN, KOORDINATOR_BGN, KEPALA_SPPG, PETUGAS_SPPG})
public class ReferensiController {
    private final DapurService dapurService;
    private final KurirService kurirService;

    public ReferensiController(DapurService d, KurirService k) {
        dapurService = d;
        kurirService = k;
    }

    @GetMapping("/api/dapur")
    public BaseResponseDTO<?> dapur() {
        return BaseResponseDTO.of(200, "Success", dapurService.findAll().stream().filter(d -> bolehDapur(d.id())).toList());
    }

    @GetMapping("/api/dapur/{id}")
    public BaseResponseDTO<?> detailDapur(@PathVariable String id) {
        wajibDapur(id);
        return BaseResponseDTO.of(200, "Success", dapurService.get(id));
    }

    @GetMapping("/api/kurir")
    public BaseResponseDTO<?> kurir() {
        return BaseResponseDTO.of(200, "Success", kurirService.findAll());
    }
}
