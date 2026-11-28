package apap.ti._6.simbg_2406426012_be;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.config.AksesDistribusiInterceptor;
import apap.ti._6.simbg_2406426012_be.dto.response.DapurResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.MenuClientMbg1;
import apap.ti._6.simbg_2406426012_be.service.NotifikasiDapurMbg4;
import apap.ti._6.simbg_2406426012_be.service.SekolahClientMbg2;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class ClientAntarServiceTests {
    private HttpServer server;
    private String url;

    @BeforeEach
    void bukaServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        url = "http://127.0.0.1:" + server.getAddress().getPort();
        server.start();
    }

    @AfterEach
    void tutupServer() {
        server.stop(0);
    }

    @Test
    void clientMenuMemakaiKontrakSekolahDanMendeteksiModeDapurYangBelumDidukung() {
        var query = new AtomicReference<String>();
        var key = new AtomicReference<String>();
        server.createContext("/api/internal/menu-siklus", exchange -> {
            query.set(exchange.getRequestURI().getQuery());
            key.set(exchange.getRequestHeaders().getFirst("X-API-KEY"));
            if (!query.get().contains("sekolahId=")) {
                json(exchange, 400, "{}");
                return;
            }
            json(exchange, 200, """
                    {"data":[{"id":"MNS0010","sekolahId":"SKL0001","status":"Disetujui","tanggal":"2026-11-30"}]}
                    """);
        });
        var client = new MenuClientMbg1(url, "key-uji");
        var tanggal = LocalDate.of(2026, 11, 30);
        assertTrue(client.untukDapur("DPR0001", tanggal).isEmpty());
        var menu = client.untukSekolah("DPR0001", "SKL0001", tanggal);
        assertEquals("MNS0010", menu.getFirst().id());
        assertEquals(tanggal, menu.getFirst().tanggal());
        assertTrue(query.get().contains("status=DISETUJUI"));
        assertTrue(query.get().contains("dapurId=DPR0001"));
        assertTrue(query.get().contains("sekolahId=SKL0001"));
        assertEquals("key-uji", key.get());
    }

    @Test
    void rekapMeneruskanJumlahDanMenerjemahkanKegagalanMbg2() {
        var key = new AtomicReference<String>();
        server.createContext("/api/internal/penerima/rekap", exchange -> {
            key.set(exchange.getRequestHeaders().getFirst("X-API-KEY"));
            if (!"sekolahId=SKL0001".equals(exchange.getRequestURI().getQuery())) {
                json(exchange, 503, "{}");
                return;
            }
            json(exchange, 200, """
                    {"data":{"sekolahId":"SKL0001","jumlahPenerimaAktif":43,"kondisiKhusus":{"DIET_KHUSUS":2}}}
                    """);
        });
        var client = new SekolahClientMbg2(url, "key-uji");
        assertEquals(43, client.rekap("SKL0001").jumlahPenerimaAktif());
        assertEquals("key-uji", key.get());
        var gagal = assertThrows(ResponseStatusException.class, () -> client.rekap("SKL0002"));
        assertEquals(503, gagal.getStatusCode().value());
    }

    @Test
    void pengirimNotifikasiMemakaiPostApiKeyDanJsonSertaMenanganiGalatPenerima() {
        var method = new AtomicReference<String>();
        var body = new AtomicReference<String>();
        var key = new AtomicReference<String>();
        server.createContext("/api/internal/sync/dapur", exchange -> {
            method.set(exchange.getRequestMethod());
            key.set(exchange.getRequestHeaders().getFirst("X-API-KEY"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            json(exchange, 503, "{}");
        });
        var dapur = new DapurResponseDTO("DPR0001", "Dapur Uji", "Jalan Uji", "Bogor", 500,
                "Admin", "123", "NONAKTIF", null, null);
        var client = new NotifikasiDapurMbg4(url, "key-uji", "push");
        assertDoesNotThrow(() -> client.kirim(new NotifikasiDapurMbg4.DapurBerubah(dapur)));
        assertEquals("POST", method.get());
        assertEquals("key-uji", key.get());
        assertTrue(body.get().contains("\"id\":\"DPR0001\""));
        assertTrue(body.get().contains("\"status\":\"NONAKTIF\""));
    }

    private static void json(HttpExchange exchange, int status, String body) throws IOException {
        try (exchange) {
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, data.length);
            exchange.getResponseBody().write(data);
        }
    }

    @Test
    void clientMenuMemvalidasiResponsDapurDanMembedakanPenolakanSekolah() {
        var tanggal = LocalDate.of(2026, 11, 30);
        var jawaban = new AtomicReference<>("""
                {"data":[{"menuSiklusId":"MNS0010","dapurId":"DPR0001","status":"DISETUJUI"}]}
                """);
        var status = new AtomicInteger(200);
        server.createContext("/api/internal/menu-siklus", exchange -> json(exchange, status.get(), jawaban.get()));
        var client = new MenuClientMbg1(url, "key-uji");
        assertEquals("MNS0010", client.untukDapur("DPR0001", tanggal).orElseThrow().getFirst().id());

        jawaban.set("{}");
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.untukDapur("DPR0001", tanggal)).getStatusCode().value());
        status.set(400);
        assertTrue(client.untukDapur("DPR0001", tanggal).isEmpty());
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.untukSekolah("DPR0001", "SKL0001", tanggal)).getStatusCode().value());
        status.set(503);
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.untukDapur("DPR0001", tanggal)).getStatusCode().value());
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> new MenuClientMbg1("", "key-uji").untukDapur("DPR0001", tanggal)).getStatusCode().value());
    }

    @Test
    void tarikSekolahMenggunakanKursorUtcDanMenolakResponsTidakLengkap() {
        var kursor = OffsetDateTime.parse("2026-11-30T10:30:00+07:00");
        var query = new AtomicReference<String>();
        var key = new AtomicReference<String>();
        var status = new AtomicInteger(200);
        var jawaban = new AtomicReference<>("""
                {"data":[{"id":"SKL0001","npsn":"12345678","namaSekolah":"SD Uji","jenjang":"SD",
                          "statusMitra":"AKTIF","alamat":"Jl. Uji","updatedAt":"2026-11-30T11:00:00+07:00"}]}
                """);
        server.createContext("/api/internal/sekolah", exchange -> {
            query.set(exchange.getRequestURI().getQuery());
            key.set(exchange.getRequestHeaders().getFirst("X-API-KEY"));
            json(exchange, status.get(), jawaban.get());
        });
        var client = new SekolahClientMbg2(url, "key-uji");
        var sekolah = client.fetch(kursor).getFirst();
        assertEquals("SKL0001", sekolah.id());
        assertEquals("updatedSince=2026-11-30T03:30:00Z", query.get());
        assertEquals("key-uji", key.get());
        assertEquals("SKL0001", client.fetch(null).getFirst().id());
        assertNull(query.get());

        jawaban.set("{}");
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.fetch(kursor)).getStatusCode().value());
        status.set(502);
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.fetch(null)).getStatusCode().value());

        var tanpaKonfigurasi = new SekolahClientMbg2(url, "");
        assertFalse(tanpaKonfigurasi.configured());
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> tanpaKonfigurasi.fetch(null)).getStatusCode().value());
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> tanpaKonfigurasi.rekap("SKL0001")).getStatusCode().value());
    }

    @Test
    void rekapMenolakIdBerbedaDanJumlahNegatif() {
        var jawaban = new AtomicReference<>("""
                {"data":{"sekolahId":"SKL0002","jumlahPenerimaAktif":43}}
                """);
        server.createContext("/api/internal/penerima/rekap", exchange -> json(exchange, 200, jawaban.get()));
        var client = new SekolahClientMbg2(url, "key-uji");
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.rekap("SKL0001")).getStatusCode().value());
        jawaban.set("""
                {"data":{"sekolahId":"SKL0001","jumlahPenerimaAktif":-1}}
                """);
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> client.rekap("SKL0001")).getStatusCode().value());
    }

    @Test
    void notifikasiPullMeneruskanSesiAdminKeEndpointSinkronMbg4() throws Exception {
        var authorization = new AtomicReference<String>();
        var method = new AtomicReference<String>();
        var bodyLength = new AtomicInteger(-1);
        var status = new AtomicInteger(204);
        var pengalihan = new AtomicInteger();
        server.createContext("/alamat-lain", exchange -> {
            pengalihan.incrementAndGet();
            json(exchange, 200, "{}");
        });
        server.createContext("/api/dapur/sinkron", exchange -> {
            try (exchange) {
                method.set(exchange.getRequestMethod());
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
                bodyLength.set(exchange.getRequestBody().readAllBytes().length);
                if (status.get() == 302) {
                    exchange.getResponseHeaders().set("Location", "/alamat-lain");
                }
                exchange.sendResponseHeaders(status.get(), -1);
            }
        });
        var perubahan = new NotifikasiDapurMbg4.DapurBerubah(new DapurResponseDTO(
                "DPR0001", "Dapur Uji", "Jalan Uji", "Bogor", 500, "Admin", "123", "AKTIF", null, null));
        var client = new NotifikasiDapurMbg4(url, "key-uji", "pull");
        client.kirim(perubahan);
        assertNull(method.get(), "Tidak memicu sinkronisasi tanpa sesi admin");

        var request = new MockHttpServletRequest("PUT", "/api/dapur/update");
        String token = EndpointDistribusiKelompokTests.token("ADMIN", "");
        request.addHeader("Authorization", token);
        var akses = new AksesDistribusi(EndpointDistribusiKelompokTests.SECRET, new JsonMapper());
        new AksesDistribusiInterceptor(akses).preHandle(request, new MockHttpServletResponse(), new Object());
        var context = new ServletRequestAttributes(request);
        RequestContextHolder.setRequestAttributes(context);
        try {
            client.kirim(perubahan);
            assertEquals("POST", method.get());
            assertEquals(token, authorization.get());
            assertEquals(0, bodyLength.get());
            status.set(302);
            client.kirim(perubahan);
            assertEquals(0, pengalihan.get(), "JWT admin tidak diteruskan ke alamat pengalihan");
            method.set(null);
            request.removeHeader("Authorization");
            client.kirim(perubahan);
            assertNull(method.get(), "Tidak memicu sinkronisasi tanpa header Authorization");
        } finally {
            RequestContextHolder.resetRequestAttributes();
            context.requestCompleted();
        }
    }
}
