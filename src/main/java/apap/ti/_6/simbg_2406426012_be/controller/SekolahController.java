package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesRole;
import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Role.*;

import apap.ti._6.simbg_2406426012_be.dto.request.*;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.SekolahService;
import apap.ti._6.simbg_2406426012_be.service.SekolahService.Penugasan;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sekolah")
public class SekolahController {
    private final SekolahService service;

    public SekolahController(SekolahService service) {
        this.service = service;
    }

    @AksesRole({ADMIN, KOORDINATOR_BGN, KEPALA_SPPG})
    @PutMapping("/update")
    public BaseResponseDTO<?> update(@RequestBody UpdateSekolahRequestDTO request) {
        return BaseResponseDTO.of(200, "Success", service.update(request.toMap()));
    }

    @GetMapping("/{id:SKL.*}")
    public BaseResponseDTO<?> get(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.get(id));
    }

    @AksesRole({ADMIN, KOORDINATOR_BGN, KEPALA_SPPG, PETUGAS_SPPG})
    @GetMapping("/{id:SKL.*}/rekap-penerima")
    public BaseResponseDTO<?> rekapPenerima(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.rekapPenerima(id));
    }

    @GetMapping
    public BaseResponseDTO<?> list(@RequestParam(required = false) String status,
            @RequestParam(required = false) String jenjang, @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String q, @RequestParam(required = false) Penugasan penugasan) {
        return BaseResponseDTO.of(200, "Success", service.list(status, jenjang, dapurId, q, penugasan));
    }
}
