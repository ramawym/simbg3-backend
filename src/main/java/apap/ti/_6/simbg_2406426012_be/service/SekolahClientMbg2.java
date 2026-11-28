package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.config.InternalApiKey;
import apap.ti._6.simbg_2406426012_be.dto.response.RekapPenerimaResponseDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class SekolahClientMbg2 implements SekolahClient {
    private final RestClient client;
    private final String key;

    public SekolahClientMbg2(@Value("${MBG2_BASE_URL:}") String url, @Value("${API_KEY:}") String key) {
        this.key = key;
        client = ClientAntarService.buat(url, key);
    }

    @Override
    public boolean configured() {
        return client != null;
    }

    @Override
    public List<SekolahMbg2> fetch(OffsetDateTime updatedSince) {
        if (!configured()) throw unavailable(null);
        try {
            var result = client.get().uri(builder -> {
                builder.path("/api/internal/sekolah");
                if (updatedSince != null) {
                    builder.queryParam("updatedSince", "{updatedSince}");
                    return builder.build(updatedSince.toInstant().toString());
                }
                return builder.build();
            }).header(InternalApiKey.HEADER, key).retrieve().body(SekolahFeed.class);
            if (result == null || result.data() == null) throw unavailable(null);
            return result.data();
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    @Override
    public RekapPenerimaResponseDTO rekap(String sekolahId) {
        if (!configured()) throw unavailable(null);
        try {
            var result = client.get().uri("/api/internal/penerima/rekap?sekolahId={id}", sekolahId)
                    .header(InternalApiKey.HEADER, key).retrieve().body(RekapFeed.class);
            var rekap = result == null ? null : result.data();
            if (rekap == null || !sekolahId.equals(rekap.sekolahId()) || rekap.jumlahPenerimaAktif() == null
                    || rekap.jumlahPenerimaAktif() < 0) {
                throw unavailable(null);
            }
            return rekap;
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    private ResponseStatusException unavailable(Exception cause) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MBG2 tidak tersedia", cause);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SekolahFeed(List<SekolahMbg2> data) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RekapFeed(RekapPenerimaResponseDTO data) {}
}
