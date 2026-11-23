package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class ReferensiController {
    private final DapurService dapurService;
    private final KurirService kurirService;

    public ReferensiController(DapurService d, KurirService k) {
        dapurService = d;
        kurirService = k;
    }

    @GetMapping("/api/dapur")
    public BaseResponseDTO<?> dapur() {
        return BaseResponseDTO.of(200, "Success", dapurService.findAll());
    }

    @GetMapping("/api/dapur/{id}")
    public BaseResponseDTO<?> detailDapur(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", dapurService.get(id));
    }

    @GetMapping("/api/kurir")
    public BaseResponseDTO<?> kurir() {
        return BaseResponseDTO.of(200, "Success", kurirService.findAll());
    }
}
