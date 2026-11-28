package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.AksesRole;
import apap.ti._6.simbg_2406426012_be.config.InternalApiKey;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.SekolahClient.SekolahMbg2;
import apap.ti._6.simbg_2406426012_be.service.SinkronSekolahService;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import static apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Role.ADMIN;

@RestController
public class SinkronSekolahController {
    private final SinkronSekolahService service;
    private final InternalApiKey apiKey;

    public SinkronSekolahController(SinkronSekolahService service, InternalApiKey apiKey) {
        this.service = service;
        this.apiKey = apiKey;
    }

    @AksesRole(ADMIN)
    @PostMapping("/api/sekolah/sinkron")
    public BaseResponseDTO<?> sinkron() {
        return BaseResponseDTO.of(200, "Sekolah berhasil disinkronkan dari MBG2", service.tarik(true));
    }

    @PostMapping("/api/internal/sync/sekolah")
    public BaseResponseDTO<?> terima(@RequestHeader(name = InternalApiKey.HEADER, required = false) String key,
            @RequestBody SekolahMbg2 data) {
        apiKey.requireValid(key);
        return BaseResponseDTO.of(200, "Sekolah berhasil disinkronkan", service.terapkan(List.of(data)));
    }
}
