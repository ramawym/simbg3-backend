package apap.ti._6.simbg_2406426012_be;

import apap.ti._6.simbg_2406426012_be.repository.DapurRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicReference;

import static apap.ti._6.simbg_2406426012_be.EndpointDistribusiKelompokTests.SECRET;
import static apap.ti._6.simbg_2406426012_be.EndpointDistribusiKelompokTests.token;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mbg3-notifikasi;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "JWT_SECRET=" + SECRET,
        "API_KEY=mbg3-notifikasi-test",
        "MBG2_BASE_URL=",
        "MBG4_DAPUR_SYNC_MODE=pull"
})
@AutoConfigureMockMvc
class NotifikasiDapurMbg4IntegrationTests {
    private static HttpServer mbg4;

    @DynamicPropertySource
    static void alamatMbg4(DynamicPropertyRegistry registry) throws IOException {
        mbg4 = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        mbg4.start();
        registry.add("MBG4_BASE_URL", () -> "http://127.0.0.1:" + mbg4.getAddress().getPort());
    }

    @AfterAll
    static void tutupMbg4() {
        if (mbg4 != null) {
            mbg4.stop(0);
        }
    }

    @Autowired MockMvc mvc;
    @Autowired DapurRepository dapur;

    @Test
    void ubahDapurMemicuPenarikanMbg4SetelahNamaBaruTerlihatDiTransaksiLain() throws Exception {
        var namaSaatSinkron = new AtomicReference<String>();
        var authorization = new AtomicReference<String>();
        mbg4.createContext("/api/dapur/sinkron", exchange -> {
            try (exchange) {
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
                namaSaatSinkron.set(dapur.findById("DPR0001").orElseThrow().getNamaDapur());
                exchange.sendResponseHeaders(204, -1);
            }
        });
        String admin = token("ADMIN", "");
        mvc.perform(put("/api/dapur/update").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"DPR0001","namaDapur":"Dapur setelah commit","alamat":"Bogor","wilayah":"Bogor",
                         "kapasitasProduksiHarian":1000,"namaPenanggungJawab":"Petugas","telepon":"021123"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.namaDapur").value("Dapur setelah commit"));
        assertEquals(admin, authorization.get());
        assertEquals("Dapur setelah commit", namaSaatSinkron.get());
    }
}
