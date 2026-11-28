package apap.ti._6.simbg_2406426012_be.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KunciSekolahTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final KunciSekolah kunci = new KunciSekolah(jdbc);

    @Test
    void konflikKunciPostgresDiterjemahkanTanpaMenutupiGalatDatabaseLain() {
        var lock = new DataAccessResourceFailureException("Kunci sedang dipakai", new SQLException("lock", "55P03"));
        var koneksi = new DataAccessResourceFailureException("Koneksi gagal", new SQLException("connection", "08006"));
        when(jdbc.queryForObject(anyString(), eq(String.class))).thenThrow(lock).thenThrow(koneksi);

        var konflik = assertThrows(IllegalStateException.class, kunci::mulaiSinkron);
        assertEquals("Sinkronisasi sekolah sedang berjalan", konflik.getMessage());
        assertSame(lock, konflik.getCause());
        assertSame(koneksi, assertThrows(DataAccessResourceFailureException.class, kunci::mulaiSinkron));
    }
}
