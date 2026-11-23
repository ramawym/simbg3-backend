package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.request.DapurRequestDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.DapurService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Profile("mbg3-local")
@RestController
@RequestMapping("/api/dapur")
public class DapurLocalController {
    private final DapurService dapur;

    public DapurLocalController(DapurService dapur) {
        this.dapur = dapur;
    }

    @GetMapping("/izin")
    public BaseResponseDTO<Boolean> izin() {
        return BaseResponseDTO.of(200, "Success", true);
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponseDTO<?> create(@RequestBody DapurRequestDTO r) {
        return BaseResponseDTO.of(201, "Success", dapur.create(r));
    }

    @PutMapping("/update")
    public BaseResponseDTO<?> update(@RequestBody DapurRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", dapur.update(r));
    }

    @DeleteMapping("/{id}/nonaktifkan")
    public BaseResponseDTO<?> deactivate(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", dapur.deactivate(id));
    }
}
