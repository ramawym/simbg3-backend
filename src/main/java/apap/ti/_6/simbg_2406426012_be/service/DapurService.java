package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.request.DapurRequestDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.DapurResponseDTO;
import java.util.List;

public interface DapurService {
    List<DapurResponseDTO> findAll();
    DapurResponseDTO get(String id);
    DapurResponseDTO create(DapurRequestDTO request);
    DapurResponseDTO update(DapurRequestDTO request);
    DapurResponseDTO deactivate(String id);
}
