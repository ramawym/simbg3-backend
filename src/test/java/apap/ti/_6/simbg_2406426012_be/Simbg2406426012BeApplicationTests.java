package apap.ti._6.simbg_2406426012_be;

import apap.ti._6.simbg_2406426012_be.model.Dapur;
import apap.ti._6.simbg_2406426012_be.model.JadwalDistribusi;
import apap.ti._6.simbg_2406426012_be.model.Sekolah;
import apap.ti._6.simbg_2406426012_be.repository.DapurRepository;
import apap.ti._6.simbg_2406426012_be.repository.JadwalDistribusiRepository;
import apap.ti._6.simbg_2406426012_be.repository.PengirimanRepository;
import apap.ti._6.simbg_2406426012_be.repository.SekolahRepository;
import apap.ti._6.simbg_2406426012_be.service.MenuClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static apap.ti._6.simbg_2406426012_be.EndpointDistribusiKelompokTests.token;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS, properties = {
        "spring.datasource.url=jdbc:h2:mem:mbg3-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "API_KEY=local-test-key",
        "JWT_SECRET=" + EndpointDistribusiKelompokTests.SECRET
})
@ActiveProfiles("mbg3-local")
@AutoConfigureMockMvc
@Transactional
class Simbg2406426012BeApplicationTests {
    private static final String HEADER = "X-API-KEY";
    private static final String KEY = "local-test-key";
    private static final LocalDate TANGGAL = LocalDate.of(2026, 11, 23);
    private static final OffsetDateTime UPDATE = OffsetDateTime.parse("2026-11-23T18:00:00+07:00");

    @Autowired MockMvc mvc;
    @Autowired DapurRepository dapur;
    @Autowired JadwalDistribusiRepository jadwal;
    @Autowired PengirimanRepository pengiriman;
    @Autowired SekolahRepository sekolah;
    @MockitoBean MenuClient menu;

    @BeforeEach
    void menuDisetujui() {
        EndpointDistribusiKelompokTests.siapkanMenu(menu);
    }

    @Test
    void daftarDapurInternalMenolakKeyKosongDanSalah() throws Exception {
        mvc.perform(get("/api/internal/dapur").param("updatedSince", "invalid"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/internal/dapur").header(HEADER, "wrong"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/internal/dapur/DPR0001"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void daftarDapurInternalMemakaiBatasWaktuEksklusif() throws Exception {
        var lama = dapur.findById("DPR0001").orElseThrow();
        var baru = dapur.findById("DPR0002").orElseThrow();
        lama.setUpdatedAt(UPDATE);
        baru.setUpdatedAt(UPDATE.plusSeconds(1));
        for (String id : List.of("DPR0003", "DPR0004", "DPR0005")) {
            dapur.findById(id).orElseThrow().setUpdatedAt(UPDATE.minusDays(1));
        }
        mvc.perform(get("/api/internal/dapur").header(HEADER, KEY).param("updatedSince", UPDATE.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value("DPR0002"))
                .andExpect(jsonPath("$.data[0].status").value("AKTIF"))
                .andExpect(jsonPath("$.data[0].updatedAt").value("2026-11-23T18:00:01+07:00"));
        mvc.perform(get("/api/internal/dapur").header(HEADER, KEY)
                        .param("updatedSince", UPDATE.plusSeconds(1).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void detailDapurInternalMenampilkanAtributDanMengembalikan404() throws Exception {
        mvc.perform(get("/api/internal/dapur/DPR0001").header(HEADER, KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("DPR0001"))
                .andExpect(jsonPath("$.data.namaDapur").isNotEmpty())
                .andExpect(jsonPath("$.data.kapasitasProduksiHarian").value(1000))
                .andExpect(jsonPath("$.data.status").value("AKTIF"))
                .andExpect(jsonPath("$.data.updatedAt").isNotEmpty());
        mvc.perform(get("/api/internal/dapur/DPR9999").header(HEADER, KEY))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void updatedSinceTidakValidMenghasilkan400() throws Exception {
        mvc.perform(get("/api/internal/dapur").header(HEADER, KEY).param("updatedSince", "invalid"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void ruteApiLamaTidakTersedia() throws Exception {
        for (String path : List.of("/", "/jadwal", "/pengiriman", "/sekolah")) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
        mvc.perform(post("/konfirmasi/cek").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/home").header(AUTHORIZATION, token("ADMIN", ""))).andExpect(status().isOk()).andExpect(jsonPath("$.data.jadwalHariIni").isNumber());
    }

    @Test
    void kapasitasDapurTidakBolehTurunDiBawahJadwalAktif() throws Exception {
        var rencana = buatJadwal(500);
        mvc.perform(put("/api/dapur/update").header(AUTHORIZATION, token("ADMIN", "")).contentType(MediaType.APPLICATION_JSON).content("""
                {"id":"DPR0001","namaDapur":"Dapur Bogor","alamat":"Bogor","wilayah":"Bogor",
                 "kapasitasProduksiHarian":499,"namaPenanggungJawab":"Petugas","telepon":"021123"}
                """))
                .andExpect(status().isConflict());
        assertEquals(1000, rencana.getDapur().getKapasitasProduksiHarian());
    }

    @Test
    void finalisasiMenjelaskanSekolahYangBelumDialokasikan() throws Exception {
        var rencana = buatJadwal(500);
        var belum = buatSekolah("SKL9011", rencana.getDapur(), 100, "AKTIF");
        buatSekolah("SKL9012", rencana.getDapur(), 100, "AKTIF");
        buatSekolah("SKL9013", rencana.getDapur(), null, "AKTIF");
        buatSekolah("SKL9014", null, null, "AKTIF");
        mvc.perform(post("/api/pengiriman/create").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001"))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"jadwalId":"JDL9001","sekolahId":"SKL9012","jumlahPorsiDikirim":100}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/jadwal/{id}", rencana.getId()).header(AUTHORIZATION, token("ADMIN", "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sekolahBelumDialokasikan.length()").value(1))
                .andExpect(jsonPath("$.data.sekolahBelumDialokasikan[0].id").value(belum.getId()));
        mvc.perform(put("/api/jadwal/{id}/finalisasi", rencana.getId()).header(AUTHORIZATION, token("KEPALA_SPPG", "DPR0001")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Sekolah belum dialokasikan: Sekolah SKL9011 (SKL9011)"));
        assertEquals("DRAF", rencana.getStatus());
    }

    @Test
    void alokasiManualMenolakSekolahNonaktifDengan409() throws Exception {
        var rencana = buatJadwal(500);
        var target = buatSekolah("SKL9011", rencana.getDapur(), 100, "NONAKTIF");
        mvc.perform(post("/api/pengiriman/create").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")).contentType(MediaType.APPLICATION_JSON).content("""
                {"jadwalId":"JDL9001","sekolahId":"SKL9011","jumlahPorsiDikirim":100}
                """))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
        assertEquals(0, rencana.getTotalPorsiDialokasikan());
        assertEquals(List.of(), pengiriman.findBySekolahId(target.getId()));
    }

    @Test
    void alokasiManualMenolakSekolahDapurLainDengan409() throws Exception {
        buatJadwal(500);
        buatSekolah("SKL9011", dapur.findById("DPR0002").orElseThrow(), 100, "AKTIF");
        mvc.perform(post("/api/pengiriman/create").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")).contentType(MediaType.APPLICATION_JSON).content("""
                {"jadwalId":"JDL9001","sekolahId":"SKL9011","jumlahPorsiDikirim":100}
                """))
                .andExpect(status().isConflict());
    }

    @Test
    void generateMengabaikanSekolahTanpaKebutuhanDanTidakMenggandakanAlokasi() throws Exception {
        var rencana = buatJadwal(500);
        var belumKonfigurasi = buatSekolah("SKL9011", rencana.getDapur(), null, "AKTIF");
        var siap = buatSekolah("SKL9012", rencana.getDapur(), 100, "AKTIF");
        var tanpaDapur = buatSekolah("SKL9013", null, 100, "AKTIF");
        mvc.perform(post("/api/jadwal/{id}/generate-alokasi", rencana.getId()).header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pengiriman.length()").value(1))
                .andExpect(jsonPath("$.data.pengiriman[0].sekolahId").value(siap.getId()))
                .andExpect(jsonPath("$.data.pengiriman[0].status").value("DIJADWALKAN"));
        assertEquals(100, rencana.getTotalPorsiDialokasikan());
        assertEquals(List.of(), pengiriman.findBySekolahId(belumKonfigurasi.getId()));
        assertEquals(List.of(), pengiriman.findBySekolahId(tanpaDapur.getId()));
        mvc.perform(post("/api/jadwal/{id}/generate-alokasi", rencana.getId()).header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.pengiriman").isEmpty());
        assertEquals(100, rencana.getTotalPorsiDialokasikan());
    }

    @Test
    void perubahanKonfigurasiTidakMenimpaIdentitasReplika() throws Exception {
        var s = buatSekolah("SKL9011", null, null, "AKTIF");
        mvc.perform(put("/api/sekolah/update").header(AUTHORIZATION, token("ADMIN", ""))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"SKL9011","jenjang":"TIDAK_VALID","namaKontak":"Kontak Baru"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jenjang").value("SD"))
                .andExpect(jsonPath("$.data.namaKontak").value("Kontak Baru"));
        assertEquals("SD", s.getJenjang());
    }

    @Test
    void generateTidakMengubahDataJikaPorsiKurang() throws Exception {
        var rencana = buatJadwal(150);
        buatSekolah("SKL9011", rencana.getDapur(), 100, "AKTIF");
        buatSekolah("SKL9012", rencana.getDapur(), 100, "AKTIF");
        mvc.perform(post("/api/jadwal/{id}/generate-alokasi", rencana.getId()).header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Kebutuhan alokasi melebihi sisa jadwal sebanyak 50 porsi"));
        assertEquals(0, rencana.getTotalPorsiDialokasikan());
        assertEquals(List.of(), pengiriman.findByJadwalId(rencana.getId()));
    }

    @Test
    void gagalMengakhiriJadwalDanTetapMenghitungAlokasi() throws Exception {
        var rencana = buatJadwal(500);
        buatSekolah("SKL9011", rencana.getDapur(), 100, "AKTIF");
        buatSekolah("SKL9012", rencana.getDapur(), null, "AKTIF");
        mvc.perform(post("/api/jadwal/{id}/generate-alokasi", rencana.getId()).header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001"))).andExpect(status().isCreated());
        String pengirimanId = pengiriman.findByJadwalId(rencana.getId()).getFirst().getId();
        mvc.perform(put("/api/jadwal/{id}/finalisasi", rencana.getId()).header(AUTHORIZATION, token("KEPALA_SPPG", "DPR0001"))).andExpect(status().isOk());
        mvc.perform(put("/api/pengiriman/berangkat").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")).contentType(MediaType.APPLICATION_JSON).content("""
                {"id":"%s","kurirId":"KR0001","waktuBerangkat":"2026-11-23T10:00:00+07:00"}
                """.formatted(pengirimanId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DALAM_PERJALANAN"))
                .andExpect(jsonPath("$.data.batasWaktuTiba").value("2026-11-23T14:00:00+07:00"));
        mvc.perform(put("/api/pengiriman/gagal").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")).contentType(MediaType.APPLICATION_JSON).content("""
                {"id":"%s","alasan":"Kendaraan mogok"}
                """.formatted(pengirimanId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GAGAL"))
                .andExpect(jsonPath("$.data.jumlahPorsiDiterima").value(0));
        assertEquals("SELESAI", rencana.getStatus());
        assertEquals(100, rencana.getTotalPorsiDialokasikan());
        mvc.perform(get("/api/internal/realisasi-porsi").header(HEADER, KEY).param("groupBy", "DAPUR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.porsiDiterima").value(0))
                .andExpect(jsonPath("$.data.porsiTerbuang").value(100));
    }

    private JadwalDistribusi buatJadwal(int porsi) {
        return jadwal.save(new JadwalDistribusi("JDL9001", dapur.findById("DPR0001").orElseThrow(),
                TANGGAL, porsi, 0, "DRAF", null, UPDATE, UPDATE));
    }

    private Sekolah buatSekolah(String id, Dapur pemilik, Integer porsi, String status) {
        return sekolah.save(new Sekolah(id, pemilik, "4321" + id.substring(3), "Sekolah " + id,
                "SD", "Bogor", porsi, "Petugas", "123", status, UPDATE, UPDATE));
    }
}
