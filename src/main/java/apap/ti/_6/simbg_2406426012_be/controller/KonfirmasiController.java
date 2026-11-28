package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesRole;
import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Role.*;

import apap.ti._6.simbg_2406426012_be.service.PengirimanService;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.request.CekKonfirmasiRequestDTO;
import apap.ti._6.simbg_2406426012_be.dto.request.KonfirmasiPenerimaanRequestDTO;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@AksesRole({OPERATOR_SEKOLAH})
@RequestMapping("/api/konfirmasi")
public class KonfirmasiController {
    private final PengirimanService service;

    public KonfirmasiController(PengirimanService s) {
        service = s;
    }

    @PostMapping("/cek")
    public BaseResponseDTO<?> check(@RequestBody CekKonfirmasiRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.checkConfirmation(r.toMap()));
    }

    @PutMapping
    public BaseResponseDTO<?> confirm(@RequestBody KonfirmasiPenerimaanRequestDTO r) {
        return BaseResponseDTO.of(200, "Success", service.confirm(r.toMap()));
    }
}
