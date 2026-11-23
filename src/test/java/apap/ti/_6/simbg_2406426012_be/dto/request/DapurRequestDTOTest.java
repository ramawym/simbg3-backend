package apap.ti._6.simbg_2406426012_be.dto.request;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DapurRequestDTOTest {
    @Test
    void kapasitasHarusLebihDariSeratus() {
        assertThrows(IllegalArgumentException.class, () -> request("Dapur", 100));
        assertDoesNotThrow(() -> request("Dapur", 101));
    }

    @Test
    void tolakNamaDapurKosong() {
        assertThrows(IllegalArgumentException.class, () -> request("  ", 101));
    }

    private DapurRequestDTO request(String nama, int kapasitas) {
        return new DapurRequestDTO(null, nama, "Bogor", "Bogor", kapasitas, "Petugas", "123");
    }
}
