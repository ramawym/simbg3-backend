package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.InternalApiKey;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class MenuClientMbg1 implements MenuClient {
    private final RestClient client;
    private final String key;

    public MenuClientMbg1(@Value("${MBG1_BASE_URL:}") String url, @Value("${API_KEY:}") String key) {
        client = ClientAntarService.buat(url, key);
        this.key = key;
    }

    @Override
    public List<Menu> untukSekolah(String dapurId, String sekolahId, LocalDate tanggal) {
        try {
            return daftar(dapurId, Optional.of(sekolahId), tanggal);
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    @Override
    public Optional<List<Menu>> untukDapur(String dapurId, LocalDate tanggal) {
        try {
            return Optional.of(daftar(dapurId, Optional.empty(), tanggal));
        } catch (HttpClientErrorException.BadRequest e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    private List<Menu> daftar(String dapurId, Optional<String> sekolahId, LocalDate tanggal) {
        if (client == null) throw unavailable(null);
        var respons = client.get().uri(uri -> uri.path("/api/internal/menu-siklus")
                        .queryParam("dapurId", dapurId).queryParamIfPresent("sekolahId", sekolahId)
                        .queryParam("tanggal", tanggal).queryParam("status", "DISETUJUI").build())
                .header(InternalApiKey.HEADER, key).retrieve().body(DaftarMenu.class);
        if (respons == null || respons.data() == null) throw unavailable(null);
        return respons.data();
    }

    private ResponseStatusException unavailable(Exception cause) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MBG1 tidak tersedia", cause);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DaftarMenu(List<Menu> data) {}
}
