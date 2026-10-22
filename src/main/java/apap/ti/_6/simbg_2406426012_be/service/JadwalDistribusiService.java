package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.response.JadwalResponseDTO;
import java.util.*;

public interface JadwalDistribusiService {
    JadwalResponseDTO create(Map<String, Object> r);

    JadwalResponseDTO update(Map<String, Object> r);

    JadwalResponseDTO get(String id);

    List<JadwalResponseDTO> list();

    List<JadwalResponseDTO> list(String status, java.time.LocalDate tanggal);

    JadwalResponseDTO finalizePlan(String id);

    JadwalResponseDTO cancel(Map<String, Object> r);
}
