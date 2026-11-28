package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.response.JadwalResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.SalinJadwalResponseDTO;
import java.time.LocalDate;
import java.util.*;

public interface JadwalDistribusiService {
    JadwalResponseDTO create(Map<String, Object> r);

    SalinJadwalResponseDTO salin(String id, LocalDate tanggalDistribusi);

    JadwalResponseDTO update(Map<String, Object> r);

    JadwalResponseDTO get(String id);

    List<JadwalResponseDTO> list(String status, String dapurId, LocalDate tanggal, LocalDate dari, LocalDate sampai, String q);

    JadwalResponseDTO finalizePlan(String id);

    JadwalResponseDTO cancel(Map<String, Object> r);
}
