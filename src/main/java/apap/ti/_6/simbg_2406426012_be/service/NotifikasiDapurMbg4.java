package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.config.InternalApiKey;
import apap.ti._6.simbg_2406426012_be.dto.response.DapurResponseDTO;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class NotifikasiDapurMbg4 {
    private static final Logger log = LoggerFactory.getLogger(NotifikasiDapurMbg4.class);
    private final RestClient client;
    private final String key;
    private final Mode mode;

    public NotifikasiDapurMbg4(@Value("${MBG4_BASE_URL:}") String url, @Value("${API_KEY:}") String key,
            @Value("${MBG4_DAPUR_SYNC_MODE:push}") String mode) {
        client = ClientAntarService.buat(url, key);
        this.key = key;
        this.mode = Mode.valueOf(mode.strip().toUpperCase(Locale.ROOT));
        if (!url.isBlank() && key.isBlank()) log.warn("Notifikasi Dapur ke MBG4 memerlukan API_KEY");
    }

    @TransactionalEventListener
    public void kirim(DapurBerubah perubahan) {
        if (client == null) return;
        DapurResponseDTO dapur = perubahan.dapur();
        try {
            var request = client.post();
            if (mode == Mode.PULL) {
                var aktor = AksesDistribusi.aktorSaatIni();
                if (aktor == null || aktor.role() != AksesDistribusi.Role.ADMIN
                        || !(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes http)) {
                    log.warn("Pemicu sinkronisasi Dapur {} ke MBG4 memerlukan sesi ADMIN", dapur.id());
                    return;
                }
                String authorization = http.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (authorization == null || !authorization.startsWith("Bearer ")) {
                    log.warn("Pemicu sinkronisasi Dapur {} ke MBG4 memerlukan JWT Profile", dapur.id());
                    return;
                }
                request.uri("/api/dapur/sinkron").header(HttpHeaders.AUTHORIZATION, authorization);
            } else {
                request.uri("/api/internal/sync/dapur").header(InternalApiKey.HEADER, key).body(dapur);
            }
            var respons = request.retrieve().toBodilessEntity();
            if (!respons.getStatusCode().is2xxSuccessful()) {
                log.warn("Notifikasi Dapur {} ke MBG4 gagal dengan HTTP {}", dapur.id(), respons.getStatusCode().value());
            }
        } catch (RestClientException e) {
            log.warn("Notifikasi Dapur {} ke MBG4 gagal ({})", dapur.id(), e.getClass().getSimpleName());
        }
    }

    private enum Mode { PUSH, PULL }

    public record DapurBerubah(DapurResponseDTO dapur) {}
}
