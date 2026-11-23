package apap.ti._6.simbg_2406426012_be.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InternalApiKeyTest {
    @Test
    void hanyaTerimaKeyYangSamaPersis() {
        var check = new InternalApiKey("local-test-key");
        assertDoesNotThrow(() -> check.requireValid("local-test-key"));
        assertThrows(InternalApiKey.InvalidKeyException.class, () -> check.requireValid(null));
        assertThrows(InternalApiKey.InvalidKeyException.class, () -> check.requireValid("local-test-key "));
    }

    @Test
    void tolakPermintaanJikaKeyBelumDikonfigurasi() {
        var check = new InternalApiKey("");
        assertThrows(InternalApiKey.InvalidKeyException.class, () -> check.requireValid(""));
    }
}
