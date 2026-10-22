package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.response.DapurResponseDTO;
import apap.ti._6.simbg_2406426012_be.repository.DapurRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DapurServiceImpl implements DapurService {
    private final DapurRepository repository;

    public DapurServiceImpl(DapurRepository repository) {
        this.repository = repository;
    }

    public List<DapurResponseDTO> findAll() {
        return repository
                .findAll().stream().map(d -> new DapurResponseDTO(d.getId(), d.getNamaDapur(), d.getAlamat(),
                        d.getWilayah(), d.getKapasitasProduksiHarian(), d.getNamaPenanggungJawab(), d.getTelepon()))
                .toList();
    }
}
