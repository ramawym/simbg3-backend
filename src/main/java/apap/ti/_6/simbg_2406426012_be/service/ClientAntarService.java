package apap.ti._6.simbg_2406426012_be.service;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

final class ClientAntarService {
    private ClientAntarService() {}

    static RestClient buat(String url, String key) {
        if (url.isBlank() || key.isBlank()) return null;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().baseUrl(url.strip()).requestFactory(factory).build();
    }
}
