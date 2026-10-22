package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.response.SekolahResponseDTO;
import java.util.*;

public interface SekolahService {
    SekolahResponseDTO create(Map<String, Object> request);

    SekolahResponseDTO update(Map<String, Object> request);

    SekolahResponseDTO get(String id);

    List<SekolahResponseDTO> list();

    List<SekolahResponseDTO> list(String status, String jenjang, String dapurId, String query);

    SekolahResponseDTO deactivate(String id);
}
