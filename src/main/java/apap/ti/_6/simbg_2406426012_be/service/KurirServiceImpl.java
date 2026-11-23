package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.response.KurirResponseDTO;
import apap.ti._6.simbg_2406426012_be.repository.KurirRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Locale;

@Service
public class KurirServiceImpl implements KurirService {
    private final KurirRepository repository;

    public KurirServiceImpl(KurirRepository repository) {
        this.repository = repository;
    }

    public List<KurirResponseDTO> findAll() {
        return repository.findAll().stream().map(k -> new KurirResponseDTO(k.getId(), k.getNama(), k.getTelepon(),
                k.getJenisKendaraan().toUpperCase(Locale.ROOT), k.getPlatNomor())).toList();
    }
}
