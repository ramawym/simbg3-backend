package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.RiwayatStatusPengirimanRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;

@Service
@Transactional
public class RiwayatStatusPengirimanServiceImpl implements RiwayatStatusPengirimanService {
    private final RiwayatStatusPengirimanRepository repository;
    private final JdbcTemplate jdbc;

    public RiwayatStatusPengirimanServiceImpl(RiwayatStatusPengirimanRepository repository, JdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    public void recordInitial(Pengiriman p, OffsetDateTime at) {
        record(p, null, p.getStatus(), "Alokasi dibuat", at);
    }

    public void recordTransition(Pengiriman p, String next, String note, OffsetDateTime at) {
        record(p, p.getStatus(), next, note, at);
        p.setStatus(next);
        p.setUpdatedAt(at);
    }

    private void record(Pengiriman p, String old, String next, String note, OffsetDateTime at) {
        long number = jdbc.queryForObject("select nextval('riwayat_status_pengiriman_id_seq')", Long.class);
        repository.save(new RiwayatStatusPengiriman("RSP%04d".formatted(number), p, old, next, at, note, at));
    }
}
