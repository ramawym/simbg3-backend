package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesRole;
import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Role.*;

import apap.ti._6.simbg_2406426012_be.service.PengirimanService;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.request.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pengiriman")
public class PengirimanController {
    private final PengirimanService service;

    public PengirimanController(PengirimanService s) {
        service = s;
    }

    @GetMapping
    public BaseResponseDTO<?> list(@RequestParam(required = false) String status,
            @RequestParam(required = false) String dapurId, @RequestParam(required = false) String q) {
        return BaseResponseDTO.of(200, "Success", service.list(status, dapurId, q));
    }

    @GetMapping("/{id}")
    public BaseResponseDTO<?> get(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.get(id));
    }

    @AksesRole({ADMIN, KOORDINATOR_BGN, KEPALA_SPPG, PETUGAS_SPPG})
    @GetMapping("/antrian-konfirmasi")
    public BaseResponseDTO<?> queue() {
        var queue = service.queue();
        return BaseResponseDTO.of(200, queue.message(), queue.items());
    }

    @AksesRole({ADMIN, PETUGAS_SPPG})
    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponseDTO<?> create(@RequestBody CreatePengirimanRequestDTO r) {
        return BaseResponseDTO.of(201, "Success", service.create(r.toMap()));
    }

    @AksesRole({PETUGAS_SPPG})
    @PutMapping("/update")
    public BaseResponseDTO<?> update(@RequestBody UpdatePengirimanRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.update(r.toMap()));
    }

    @AksesRole({PETUGAS_SPPG})
    @DeleteMapping("/{id}/batalkan")
    public BaseResponseDTO<?> cancel(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.cancel(id));
    }

    @AksesRole({PETUGAS_SPPG})
    @PutMapping("/berangkat")
    public BaseResponseDTO<?> depart(@RequestBody BerangkatkanPengirimanRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.depart(r.toMap()));
    }

    @AksesRole({PETUGAS_SPPG})
    @PutMapping("/gagal")
    public BaseResponseDTO<?> fail(@RequestBody TandaiGagalRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.fail(r.toMap()));
    }

    @AksesRole({ADMIN, KOORDINATOR_BGN, KEPALA_SPPG})
    @GetMapping("/statistik")
    public BaseResponseDTO<?> stats(@RequestParam(defaultValue = "BULANAN") String period, @RequestParam int year) {
        return BaseResponseDTO.of(200, "Success", service.statistics(period, year));
    }
}
