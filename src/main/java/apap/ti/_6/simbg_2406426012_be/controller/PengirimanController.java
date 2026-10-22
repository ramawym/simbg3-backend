package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.service.PengirimanService;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.request.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping({"/api/pengiriman", "/pengiriman"})
public class PengirimanController {
    private final PengirimanService service;

    public PengirimanController(PengirimanService s) {
        service = s;
    }

    @GetMapping
    public BaseResponseDTO<?> list() {
        return BaseResponseDTO.of(200, "Success", service.list());
    }

    @GetMapping("/{id}")
    public BaseResponseDTO<?> get(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.get(id));
    }

    @GetMapping("/antrian-konfirmasi")
    public BaseResponseDTO<?> queue() {
        return BaseResponseDTO.of(200, "Success", service.queue());
    }

    @PostMapping("/create")
    public BaseResponseDTO<?> create(@RequestBody CreatePengirimanRequestDTO r) {
        return BaseResponseDTO.of(201, "Success", service.create(r.toMap()));
    }

    @PutMapping("/update")
    public BaseResponseDTO<?> update(@RequestBody UpdatePengirimanRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.update(r.toMap()));
    }

    @DeleteMapping("/api/pengiriman/{id}/batalkan")
    public BaseResponseDTO<?> cancel(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.cancel(id));
    }

    @PutMapping("/berangkat")
    public BaseResponseDTO<?> depart(@RequestBody BerangkatkanPengirimanRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.depart(r.toMap()));
    }

    @PutMapping("/gagal")
    public BaseResponseDTO<?> fail(@RequestBody TandaiGagalRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.fail(r.toMap()));
    }

    @PostMapping("/{id}/generate-alokasi")
    public BaseResponseDTO<?> generate(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.generate(id));
    }

    @GetMapping("/statistik")
    public BaseResponseDTO<?> stats(@RequestParam int tahun, @RequestParam(defaultValue = "BULANAN") String periode) {
        return BaseResponseDTO.of(200, "Success", service.statistics(tahun, periode));
    }
}
