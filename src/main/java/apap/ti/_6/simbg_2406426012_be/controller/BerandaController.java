package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.service.PengirimanService;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import org.springframework.web.bind.annotation.*;

@RestController
public class BerandaController {
    private final PengirimanService service;

    public BerandaController(PengirimanService s) {
        service = s;
    }

    @GetMapping({"/", "/api/home"})
    public BaseResponseDTO<?> home() {
        return BaseResponseDTO.of(200, "Success", service.dashboard());
    }
}
