package apap.ti._6.simbg_2406426012_be;

import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi;
import apap.ti._6.simbg_2406426012_be.config.AksesDistribusiInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static apap.ti._6.simbg_2406426012_be.EndpointDistribusiKelompokTests.SECRET;
import static apap.ti._6.simbg_2406426012_be.EndpointDistribusiKelompokTests.token;
import static apap.ti._6.simbg_2406426012_be.EndpointDistribusiKelompokTests.tokenUji;
import static org.junit.jupiter.api.Assertions.*;

class AksesDistribusiTests {
    private static final String HEADER = "{\"alg\":\"HS256\"}";
    private final AksesDistribusi akses = new AksesDistribusi(SECRET, new JsonMapper());

    @Test
    void tokenKosongRusakAtauDariSecretLainDitolak() throws Exception {
        String admin = token("ADMIN", "");
        assertTrue(akses.bolehKelolaDapur(admin));
        assertThrows(AksesDistribusi.Unauthorized.class, () -> akses.bolehKelolaDapur("Bearer satu.bagian"));
        assertThrows(AksesDistribusi.Unauthorized.class, () -> akses.bolehKelolaDapur("Bearer !.!.!"));
        var secretLain = new AksesDistribusi("uji-integrasi-dengan-secret-yang-berbeda", new JsonMapper());
        assertThrows(AksesDistribusi.Unauthorized.class, () -> secretLain.bolehKelolaDapur(admin));
    }

    @Test
    void jwtHarusMemilikiAlgoritmeKlaimDanMasaBerlakuYangSesuai() throws Exception {
        long sekarang = Instant.now().getEpochSecond();
        String valid = """
                {"sub":"AKN0001","role":"ADMIN","exp":%d}
                """.formatted(sekarang + 600);
        String tanpaSub = """
                {"sub":"","role":"ADMIN","exp":%d}
                """.formatted(sekarang + 600);
        String belumBerlaku = """
                {"sub":"AKN0001","role":"ADMIN","nbf":%d,"exp":%d}
                """.formatted(sekarang + 60, sekarang + 600);
        String kedaluwarsa = """
                {"sub":"AKN0001","role":"ADMIN","exp":%d}
                """.formatted(sekarang - 1);
        assertTrue(akses.bolehKelolaDapur(tokenUji(HEADER, valid)));
        for (String ditolak : new String[] {
                tokenUji("{\"alg\":\"HS512\"}", valid), tokenUji(HEADER, tanpaSub),
                tokenUji(HEADER, belumBerlaku), tokenUji(HEADER, kedaluwarsa) }) {
            assertThrows(AksesDistribusi.Unauthorized.class, () -> akses.bolehKelolaDapur(ditolak));
        }
    }

    @Test
    void peranDanCakupanDapurDiperiksaSebelumMemberiAksesLaporan() throws Exception {
        String kepala = token("KEPALA_SPPG", "DPR0001");
        assertEquals("DPR0001", akses.cakupanLaporan(kepala, "DPR0001"));
        assertThrows(AksesDistribusi.Terlarang.class, () -> akses.cakupanLaporan(kepala, "DPR0002"));
        assertThrows(AksesDistribusi.Terlarang.class,
                () -> akses.cakupanLaporan(token("KEPALA_SPPG", ""), null));
        assertThrows(AksesDistribusi.Terlarang.class,
                () -> akses.cakupanLaporan(token("OPERATOR_SEKOLAH", ""), null));
        assertThrows(AksesDistribusi.Terlarang.class,
                () -> akses.wajibAdmin(token("PETUGAS_SPPG", "DPR0001")));
        assertThrows(AksesDistribusi.Terlarang.class,
                () -> akses.bolehKelolaDapur(token("PERAN_ASING", "")));
    }

    @Test
    void preflightTidakMemerlukanHeaderToken() {
        var request = new MockHttpServletRequest("OPTIONS", "/api/dapur");
        var interceptor = new AksesDistribusiInterceptor(akses);
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }
}
