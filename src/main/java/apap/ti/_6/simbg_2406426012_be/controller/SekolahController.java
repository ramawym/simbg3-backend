package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.request.*;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.SekolahService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({ "/api/sekolah", "/sekolah" })
public class SekolahController {
    private final SekolahService service;

    public SekolahController(SekolahService service) {
        this.service = service;
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public BaseResponseDTO<?> create(@RequestBody CreateSekolahRequestDTO request) {
        return BaseResponseDTO.of(201, "Success", service.create(request.toMap()));
    }

    @PutMapping("/update")
    public BaseResponseDTO<?> update(@RequestBody UpdateSekolahRequestDTO request) {
        return BaseResponseDTO.of(200, "Success", service.update(request.toMap()));
    }

    @DeleteMapping("/{id}/nonaktifkan")
    public BaseResponseDTO<?> deactivate(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.deactivate(id));
    }

    @GetMapping("/{id}")
    public BaseResponseDTO<?> get(@PathVariable String id) {
        return BaseResponseDTO.of(200, "Success", service.get(id));
    }

    @GetMapping
    public BaseResponseDTO<?> list(@RequestParam(required = false) String status,
            @RequestParam(required = false) String jenjang, @RequestParam(required = false) String dapurId,
            @RequestParam(required = false) String q) {
        return BaseResponseDTO.of(200, "Success", service.list(status, jenjang, dapurId, q));
    }
}
