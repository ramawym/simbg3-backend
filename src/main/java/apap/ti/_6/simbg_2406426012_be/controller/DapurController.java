package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesRole;
import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Role.*;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.dto.request.DapurRequestDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.DapurService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@AksesRole({ADMIN})
@RequestMapping("/api/dapur")
public class DapurController {
    private final DapurService dapur;
    private final AksesDistribusi akses;

    public DapurController(DapurService dapur, AksesDistribusi akses) {
        this.dapur = dapur;
        this.akses = akses;
    }

    @AksesRole({ADMIN, KOORDINATOR_BGN, KEPALA_SPPG, PETUGAS_SPPG})
    @GetMapping("/izin")
    public BaseResponseDTO<Boolean> izin(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token) {
        return BaseResponseDTO.of(200, "Success", akses.bolehKelolaDapur(token));
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponseDTO<?> create(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestBody DapurRequestDTO r) {
        akses.wajibAdmin(token);
        return BaseResponseDTO.of(201, "Success", dapur.create(r));
    }

    @PutMapping("/update")
    public BaseResponseDTO<?> update(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token,
            @RequestBody DapurRequestDTO r) {
        akses.wajibAdmin(token);
        return BaseResponseDTO.of(200, "Success", dapur.update(r));
    }

    @DeleteMapping("/{id}/nonaktifkan")
    public BaseResponseDTO<?> deactivate(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable String id) {
        akses.wajibAdmin(token);
        return BaseResponseDTO.of(200, "Success", dapur.deactivate(id));
    }
}
