package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.request.*;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.GenerateAlokasiResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.JadwalDistribusiService;
import apap.ti._6.simbg_2406426012_be.service.PengirimanService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
@RequestMapping({ "/api/jadwal", "/jadwal" })
public class JadwalController {
    private final JadwalDistribusiService service;
    private final PengirimanService pengirimanService;

    public JadwalController(JadwalDistribusiService service, PengirimanService pengirimanService) {
        this.service = service;
        this.pengirimanService = pengirimanService;
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponseDTO<?> create(@RequestBody CreateJadwalRequestDTO request) {
        return BaseResponseDTO.of(201, "Success", service.create(request.toMap()));
    }

    @PutMapping("/update")
    public BaseResponseDTO<?> update(@RequestBody UpdateJadwalRequestDTO request) {
        return BaseResponseDTO.of(200, "Success", service.update(request.toMap()));
    }

    @PutMapping("/{id}/finalisasi")
    public BaseResponseDTO<?> finalizePlan(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.finalizePlan(id));
    }

    @PutMapping("/batalkan")
    public BaseResponseDTO<?> cancel(@RequestBody BatalkanJadwalRequestDTO request) {
        return BaseResponseDTO.of(200, "Success", service.cancel(request.toMap()));
    }

    @PostMapping("/{id}/generate-alokasi")
    public ResponseEntity<BaseResponseDTO<?>> generate(@PathVariable String id) {
        GenerateAlokasiResponseDTO result = pengirimanService.generate(id);
        int status = result.pengiriman().isEmpty() ? 200 : 201;
        return ResponseEntity.status(status).body(BaseResponseDTO.of(status, result.message(), result));
    }

    @GetMapping("/{id}")
    public BaseResponseDTO<?> get(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.get(id));
    }

    @GetMapping
    public BaseResponseDTO<?> list(@RequestParam(required = false) String status,
            @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tanggal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dari,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sampai,
            @RequestParam(required = false) String q) {
        return BaseResponseDTO.of(200, "Success", service.list(status, dapurId, tanggal, dari, sampai, q));
    }
}
