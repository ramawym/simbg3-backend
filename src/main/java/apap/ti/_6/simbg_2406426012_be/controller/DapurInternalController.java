package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.InternalApiKey;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.DapurResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.DapurService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/internal")
public class DapurInternalController {
    private final DapurService dapur;
    private final InternalApiKey apiKey;

    public DapurInternalController(DapurService dapur, InternalApiKey apiKey) {
        this.dapur = dapur;
        this.apiKey = apiKey;
    }

    @GetMapping("/dapur")
    public BaseResponseDTO<List<DapurResponseDTO>> list(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key,
            @RequestParam(required = false) String updatedSince) {
        apiKey.requireValid(key);
        var data = updatedSince == null ? dapur.findAll() : dapur.findUpdatedAfter(OffsetDateTime.parse(updatedSince));
        return BaseResponseDTO.of(200, "Success", data);
    }

    @GetMapping("/dapur/{id}")
    public BaseResponseDTO<DapurResponseDTO> detail(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key, @PathVariable String id) {
        apiKey.requireValid(key);
        return BaseResponseDTO.of(200, "Success", dapur.get(id));
    }

    @GetMapping("/compat/mbg4/api/internal/dapur")
    public List<DapurMbg4> listUntukMbg4(
            @RequestHeader(name = InternalApiKey.HEADER, required = false) String key) {
        apiKey.requireValid(key);
        return dapur.findAll().stream()
                .map(d -> new DapurMbg4(d.id(), d.namaDapur(), d.alamat(), d.status(), d.updatedAt().toLocalDateTime()))
                .toList();
    }

    public record DapurMbg4(String id, String namaDapur, String alamat, String status, LocalDateTime updatedAt) {}
}
