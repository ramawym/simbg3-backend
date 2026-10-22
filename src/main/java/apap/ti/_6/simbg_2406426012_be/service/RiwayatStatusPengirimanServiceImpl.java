package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.RiwayatStatusPengirimanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;

@Service
@Transactional
public class RiwayatStatusPengirimanServiceImpl implements RiwayatStatusPengirimanService {
    private final RiwayatStatusPengirimanRepository repository;

    public RiwayatStatusPengirimanServiceImpl(RiwayatStatusPengirimanRepository repository) {
        this.repository = repository;
    }

    public void recordTransition(Pengiriman p, String next, String note, OffsetDateTime at) {
        String old = p.getStatus();
        repository.save(
                new RiwayatStatusPengiriman("RWT%04d".formatted(repository.count() + 1), p, old, next, at, note, at));
        p.setStatus(next);
        p.setUpdatedAt(at);
    }
}
