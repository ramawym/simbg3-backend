package apap.ti._6.simbg_2406426012_be.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalApiKey {
    public static final String HEADER = "X-API-KEY";
    private final byte[] expected;

    public InternalApiKey(@Value("${API_KEY:}") String configuredKey) {
        expected = configuredKey.isBlank() ? new byte[0] : configuredKey.getBytes(StandardCharsets.UTF_8);
    }

    public void requireValid(String provided) {
        if (expected.length == 0 || provided == null
                || !MessageDigest.isEqual(expected, provided.getBytes(StandardCharsets.UTF_8))) {
            throw new InvalidKeyException();
        }
    }

    public static final class InvalidKeyException extends RuntimeException {
        private InvalidKeyException() {
            super("API key internal tidak valid");
        }
    }
}
