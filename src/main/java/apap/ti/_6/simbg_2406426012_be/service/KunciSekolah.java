package apap.ti._6.simbg_2406426012_be.service;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class KunciSekolah {
    private final JdbcTemplate jdbc;

    public KunciSekolah(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void mulaiSinkron() {
        try {
            jdbc.queryForObject("select nama from mbg3_kunci where nama = 'sinkron_sekolah' for update nowait",
                    String.class);
        } catch (DataAccessException e) {
            if (e.getCause() instanceof SQLException sql
                    && ("55P03".equals(sql.getSQLState()) || sql.getErrorCode() == 50200)) {
                throw new IllegalStateException("Sinkronisasi sekolah sedang berjalan", e);
            }
            throw e;
        }
    }

    public OffsetDateTime kursorTarik() {
        return jdbc.queryForObject("select kursor from mbg3_kunci where nama = 'sinkron_sekolah'",
                (row, index) -> row.getObject(1, OffsetDateTime.class));
    }

    public void simpanKursorTarik(OffsetDateTime kursor) {
        jdbc.update("update mbg3_kunci set kursor = ? where nama = 'sinkron_sekolah'", kursor);
    }

    // Ambil sebelum mengunci Sekolah, Dapur, atau Jadwal agar sinkron dan alokasi konsisten.
    public void aksesPenugasan() {
        jdbc.queryForObject("select nama from mbg3_kunci where nama = 'penugasan_sekolah' for update", String.class);
    }
}
