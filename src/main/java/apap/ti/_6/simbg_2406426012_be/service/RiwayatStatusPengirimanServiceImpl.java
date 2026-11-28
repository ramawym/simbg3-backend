package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman.Sumber;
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
        record(p, null, p.getStatus(), "Alokasi dibuat", at, Sumber.MANUAL);
    }

    public void recordTransition(Pengiriman p, String next, String note, OffsetDateTime at) {
        transition(p, next, note, at, Sumber.MANUAL);
    }

    public void recordSystemTransition(Pengiriman p, String next, String note, OffsetDateTime at) {
        transition(p, next, note, at, Sumber.SISTEM);
    }

    private void transition(Pengiriman p, String next, String note, OffsetDateTime at, Sumber sumber) {
        record(p, p.getStatus(), next, note, at, sumber);
        p.setStatus(next);
        p.setUpdatedAt(at);
    }

    private void record(Pengiriman p, String old, String next, String note, OffsetDateTime at, Sumber sumber) {
        long number = jdbc.queryForObject("select nextval('riwayat_status_pengiriman_id_seq')", Long.class);
        var aktor = sumber == Sumber.MANUAL ? AksesDistribusi.aktorSaatIni() : null;
        String idPelaku = aktor == null ? "SISTEM" : aktor.id();
        String peran = aktor == null ? "SISTEM" : aktor.role().name();
        var riwayat = new RiwayatStatusPengiriman("RPG%04d".formatted(number), p, old, next, at, note, at,
                idPelaku, peran, sumber);
        riwayat.setNamaPelaku(aktor == null ? "SISTEM" : aktor.nama());
        repository.save(riwayat);
    }
}
