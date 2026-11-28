package apap.ti._6.simbg_2406426012_be;

import apap.ti._6.simbg_2406426012_be.model.JadwalDistribusi;
import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman;
import apap.ti._6.simbg_2406426012_be.model.Sekolah;
import apap.ti._6.simbg_2406426012_be.repository.DapurRepository;
import apap.ti._6.simbg_2406426012_be.repository.JadwalDistribusiRepository;
import apap.ti._6.simbg_2406426012_be.repository.PengirimanRepository;
import apap.ti._6.simbg_2406426012_be.repository.RiwayatStatusPengirimanRepository;
import apap.ti._6.simbg_2406426012_be.repository.SekolahRepository;
import apap.ti._6.simbg_2406426012_be.dto.response.RekapPenerimaResponseDTO;
import apap.ti._6.simbg_2406426012_be.service.KunciSekolah;
import apap.ti._6.simbg_2406426012_be.service.MenuClient;
import apap.ti._6.simbg_2406426012_be.service.RiwayatStatusPengirimanService;
import apap.ti._6.simbg_2406426012_be.service.SekolahClient;
import apap.ti._6.simbg_2406426012_be.service.SekolahClient.SekolahMbg2;
import apap.ti._6.simbg_2406426012_be.service.SekolahService;
import apap.ti._6.simbg_2406426012_be.service.SinkronSekolahService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mbg3-kelompok;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "JWT_SECRET=" + EndpointDistribusiKelompokTests.SECRET,
        "API_KEY=mbg3-internal-test-key"
})
@AutoConfigureMockMvc
@Transactional
class EndpointDistribusiKelompokTests {
    static final String SECRET = "secret-yang-hanya-dipakai-test-endpoint-kelompok";
    private static final OffsetDateTime WAKTU = OffsetDateTime.parse("2026-11-23T10:00:00+07:00");

    @Autowired MockMvc mvc;
    @Autowired DapurRepository dapur;
    @Autowired JadwalDistribusiRepository jadwal;
    @Autowired SekolahRepository sekolah;
    @Autowired PengirimanRepository pengiriman;
    @Autowired RiwayatStatusPengirimanRepository riwayat;
    @Autowired SinkronSekolahService sinkron;
    @Autowired SekolahService sekolahService;
    @Autowired TransactionTemplate transaksi;
    @Autowired KunciSekolah kunci;
    @Autowired RiwayatStatusPengirimanService riwayatService;
    @MockitoBean MenuClient menu;
    @MockitoBean SekolahClient sekolahClient;

    @BeforeEach
    void menuDisetujui() {
        siapkanMenu(menu);
    }

    static void siapkanMenu(MenuClient client) {
        when(client.untukDapur(anyString(), any(LocalDate.class))).thenReturn(Optional.of(List.of(
                new MenuClient.Menu("MNS0001", "DISETUJUI", null, null, null, null))));
        when(client.untukSekolah(anyString(), anyString(), any(LocalDate.class))).thenAnswer(invocation -> List.of(
                new MenuClient.Menu("MNS0002", "Disetujui", invocation.getArgument(0),
                        invocation.getArgument(1), invocation.getArgument(2), "SD")));
    }

    @Test
    void adminBisaTambahDanGenerateAlokasiDenganMenuYangCocok() throws Exception {
        var rencana = buatJadwal("JDL9090", "DPR0001", "DRAF");
        buatPengiriman("PGR9090", rencana, "DIBATALKAN");
        buatPengiriman("PGR9091", rencana, "DIBATALKAN");
        String admin = token("ADMIN", "");
        mvc.perform(post("/api/pengiriman/create").header(AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"jadwalId":"JDL9090","sekolahId":"SKL9090","jumlahPorsiDikirim":100}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.menuSiklusId").value("MNS0002"));
        mvc.perform(post("/api/jadwal/JDL9090/generate-alokasi").header(AUTHORIZATION, admin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pengiriman.length()").value(1))
                .andExpect(jsonPath("$.data.pengiriman[0].sekolahId").value("SKL9091"))
                .andExpect(jsonPath("$.data.pengiriman[0].menuSiklusId").value("MNS0002"));
    }

    @Test
    void generateAtomikSaatMenuTidakCocokDenganJenjang() throws Exception {
        var rencana = buatJadwal("JDL9092", "DPR0001", "DRAF");
        buatPengiriman("PGR9092", rencana, "DIBATALKAN");
        buatPengiriman("PGR9093", rencana, "DIBATALKAN");
        when(menu.untukSekolah("DPR0001", "SKL9093", WAKTU.toLocalDate()))
                .thenReturn(List.of(new MenuClient.Menu("MNS0003", "DISETUJUI", "DPR0001", "SKL9093",
                        WAKTU.toLocalDate(), "SMP")));
        mvc.perform(post("/api/jadwal/JDL9092/generate-alokasi").header(AUTHORIZATION, token("ADMIN", "")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("SKL9093")));
        assertTrue(pengiriman.findByJadwalIdAndStatusNot("JDL9092", "DIBATALKAN").isEmpty());
        assertEquals(0, rencana.getTotalPorsiDialokasikan());
    }

    @Test
    void mbg1GagalSaatPembuatanJadwalMengembalikan503TanpaMenyimpan() throws Exception {
        var tanggal = WaktuDistribusi.hariIni().plusDays(3);
        when(menu.untukDapur("DPR0001", tanggal))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MBG1 tidak tersedia"));
        mvc.perform(post("/api/jadwal/create").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001"))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"dapurId":"DPR0001","tanggalDistribusi":"%s","totalPorsiTersedia":200}
                                """.formatted(tanggal)))
                .andExpect(status().isServiceUnavailable());
        assertFalse(jadwal.existsByDapurIdAndTanggalDistribusi("DPR0001", tanggal));
    }

    @Test
    void finalisasiMenolakMenuTersimpanYangTidakLagiDisetujui() throws Exception {
        var rencana = buatJadwal("JDL9094", "DPR0001", "DRAF");
        var alokasi = buatPengiriman("PGR9094", rencana, "DIJADWALKAN");
        alokasi.setMenuSiklusId("MNS0094");
        mvc.perform(put("/api/jadwal/JDL9094/finalisasi").header(AUTHORIZATION, token("KEPALA_SPPG", "DPR0001")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("SKL9094")));
        assertEquals("DRAF", rencana.getStatus());
        assertEquals("MNS0094", alokasi.getMenuSiklusId());
    }

    @Test
    void sinkronNonaktifMembatalkanAlokasiDrafDanMempertahankanJadwalFinal() throws Exception {
        var draf = buatJadwal("JDL9095", "DPR0001", "DRAF");
        draf.setTotalPorsiDialokasikan(100);
        var batal = buatPengiriman("PGR9095", draf, "DIJADWALKAN");
        var tetap = buatPengiriman("PGR9096", buatJadwal("JDL9096", "DPR0001", "FINAL"), "DALAM_PERJALANAN");
        tetap.setSekolah(batal.getSekolah());
        String key = "mbg3-internal-test-key";
        String payload = """
                {"id":"SKL9095","npsn":"43219095","namaSekolah":"Sekolah 9095","jenjang":"SD",
                 "statusMitra":"Nonaktif","jalan":"Jl. Uji","kota":"Bogor","updatedAt":"2026-11-23T11:00:00+07:00"}
                """;
        for (int ulang = 0; ulang < 2; ulang++) {
            mvc.perform(post("/api/internal/sync/sekolah").header("X-API-KEY", key)
                            .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.jumlahDiperbarui").value(1));
        }
        assertEquals(0, draf.getTotalPorsiDialokasikan());
        assertEquals("DIBATALKAN", batal.getStatus());
        assertEquals("Jl. Uji, Bogor", batal.getSekolah().getAlamat());
        var history = riwayat.findByPengirimanIdOrderByTanggalPerubahanAsc("PGR9095");
        assertEquals(1, history.size());
        assertEquals("SISTEM", history.getFirst().getDiubahOleh());
        mvc.perform(get("/api/internal/sekolah/SKL9095/pengiriman-aktif"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/internal/sekolah/SKL9095/pengiriman-aktif").header("X-API-KEY", key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jumlahAktif").value(1))
                .andExpect(jsonPath("$.data.adaDijadwalkan").value(false))
                .andExpect(jsonPath("$.data.adaDalamPerjalanan").value(true));
        mvc.perform(get("/api/pengiriman/PGR9096").header(AUTHORIZATION, token("ADMIN", "")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.sekolahNonaktif").value(true));
    }

    @Test
    void rekapDanFilterPenugasanMematuhiScope() throws Exception {
        var sumber = buatJadwal("JDL9097", "DPR0001", "DRAF");
        buatPengiriman("PGR9097", sumber, "DIJADWALKAN");
        var belumDitugaskan = buatPengiriman("PGR9098", sumber, "DIBATALKAN").getSekolah();
        belumDitugaskan.setDapur(null);
        when(sekolahClient.rekap("SKL9097")).thenReturn(new RekapPenerimaResponseDTO("SKL9097", 35, Map.of()));
        mvc.perform(get("/api/sekolah/SKL9097/rekap-penerima").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0002")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/sekolah/SKL9097/rekap-penerima").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.jumlahPenerimaAktif").value(35));
        mvc.perform(get("/api/sekolah").param("penugasan", "BELUM_DITUGASKAN")
                        .header(AUTHORIZATION, token("KEPALA_SPPG", "DPR0001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value("SKL9098"));
    }

    @Test
    void detailSekolahMenampilkanRekapSelisihDanPeringatanTanpaLookupPadaDaftar() throws Exception {
        var sumber = buatJadwal("JDL9100", "DPR0001", "DRAF");
        var target = buatPengiriman("PGR9100", sumber, "DIJADWALKAN").getSekolah();
        target.setOperatorSekolahId("AKN0001");
        String kepala = token("KEPALA_SPPG", "DPR0001");
        when(sekolahClient.rekap(target.getId()))
                .thenReturn(new RekapPenerimaResponseDTO(target.getId(), 130, Map.of()));

        mvc.perform(get("/api/sekolah").header(AUTHORIZATION, kepala)).andExpect(status().isOk());
        mvc.perform(get("/api/sekolah/SKL9100").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0002")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/sekolah/SKL9100").header(AUTHORIZATION, token("OPERATOR_SEKOLAH", "")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.penerimaAktifTersedia").value(false));
        verify(sekolahClient, never()).rekap(anyString());

        mvc.perform(get("/api/sekolah/SKL9100").header(AUTHORIZATION, kepala))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.penerimaAktifMbg2").value(130))
                .andExpect(jsonPath("$.data.selisihKebutuhan").value(-30))
                .andExpect(jsonPath("$.data.penerimaAktifTersedia").value(true))
                .andExpect(jsonPath("$.data.peringatan").value(true));
        verify(sekolahClient).rekap(target.getId());
    }

    @Test
    void mbg2GagalTetapMemungkinkanDetailSekolahDanUbahPorsiManual() throws Exception {
        var sumber = buatJadwal("JDL9101", "DPR0001", "DRAF");
        var target = buatPengiriman("PGR9101", sumber, "DIJADWALKAN").getSekolah();
        when(sekolahClient.rekap(target.getId()))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MBG2 tidak tersedia"));
        String admin = token("ADMIN", "");
        mvc.perform(get("/api/sekolah/SKL9101").header(AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.penerimaAktifMbg2").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.selisihKebutuhan").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.penerimaAktifTersedia").value(false))
                .andExpect(jsonPath("$.data.peringatan").value(false));
        mvc.perform(put("/api/sekolah/update").header(AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"SKL9101","dapurId":"DPR0001","kebutuhanPorsiHarian":95}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kebutuhanPorsiHarian").value(95));
        verify(sekolahClient).rekap(target.getId());
        assertEquals(100, pengiriman.findById("PGR9101").orElseThrow().getKebutuhanPorsi());
    }

    @Test
    void ubahJadwalDanAlokasiMenjagaTotalDanSnapshotKebutuhan() throws Exception {
        var sumber = buatJadwal("JDL9102", "DPR0001", "DRAF");
        buatPengiriman("PGR9102", sumber, "DIJADWALKAN");
        sumber.setTotalPorsiDialokasikan(100);
        String petugas = token("PETUGAS_SPPG", "DPR0001");
        mvc.perform(put("/api/jadwal/update").header(AUTHORIZATION, petugas).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"JDL9102","totalPorsiTersedia":130}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPorsiTersedia").value(130));
        mvc.perform(put("/api/pengiriman/update").header(AUTHORIZATION, petugas).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PGR9102","jumlahPorsiDikirim":120}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jumlahPorsiDikirim").value(120))
                .andExpect(jsonPath("$.data.kebutuhanPorsi").value(100));
        mvc.perform(put("/api/pengiriman/update").header(AUTHORIZATION, petugas).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"PGR9102","jumlahPorsiDikirim":131}
                                """))
                .andExpect(status().isConflict());
        assertEquals(120, sumber.getTotalPorsiDialokasikan());
    }

    @Test
    void statistikKuartalMenampilkanPeriodeKosongDanMematuhiCakupanDapur() throws Exception {
        buatPengiriman("PGR9103", buatJadwal("JDL9103", "DPR0001", "SELESAI"), "GAGAL");
        buatPengiriman("PGR9104", buatJadwal("JDL9104", "DPR0002", "SELESAI"), "GAGAL");
        mvc.perform(get("/api/pengiriman/statistik").header(AUTHORIZATION, token("KEPALA_SPPG", "DPR0001"))
                        .param("period", "KUARTAL").param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data.length()").value(4))
                .andExpect(jsonPath("$.data.data[0].gagal").value(0))
                .andExpect(jsonPath("$.data.data[3].gagal").value(1))
                .andExpect(jsonPath("$.data.data[3].totalPorsiTerbuang").value(100));
    }

    @Test
    void konfirmasiDitolakMenyimpanStatusNamaOperatorDanPorsiTerbuang() throws Exception {
        var sumber = buatJadwal("JDL9105", "DPR0001", "FINAL");
        var kiriman = buatPengiriman("PGR9105", sumber, "DALAM_PERJALANAN");
        kiriman.setKodeKonfirmasi("KODEUJI");
        kiriman.getSekolah().setOperatorSekolahId("AKN0001");
        mvc.perform(put("/api/konfirmasi").header(AUTHORIZATION, token("OPERATOR_SEKOLAH", ""))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"PGR9105","kodeKonfirmasi":"kodeuji","waktuDiterima":"2026-11-23T11:00:00+07:00",
                                 "jenisKonfirmasi":"TOLAK","kondisiPenerimaan":"RUSAK","catatanPenerimaan":"Kemasan rusak"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DITOLAK"))
                .andExpect(jsonPath("$.data.namaPenerimaSekolah").value("Operator Uji"))
                .andExpect(jsonPath("$.data.porsiTerbuang").value(100))
                .andExpect(jsonPath("$.data.riwayat[0].dilakukanOleh").value("AKN0001"));
        assertEquals("SELESAI", sumber.getStatus());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void sinkronManualMenolakPermintaanBersamaanSelagiMengambilData() throws Exception {
        var mulai = new CountDownLatch(1);
        var lanjut = new CountDownLatch(1);
        when(sekolahClient.fetch(isNull())).thenAnswer(invocation -> {
            mulai.countDown();
            assertTrue(lanjut.await(10, TimeUnit.SECONDS));
            return List.of();
        });
        try (var executor = Executors.newSingleThreadExecutor()) {
            var pertama = executor.submit(() -> sinkron.tarik(true));
            try {
                assertTrue(mulai.await(5, TimeUnit.SECONDS));
                mvc.perform(post("/api/sekolah/sinkron").header(AUTHORIZATION, token("ADMIN", "")))
                        .andExpect(status().isConflict());
                verify(sekolahClient, times(1)).fetch(isNull());
            } finally {
                lanjut.countDown();
            }
            assertEquals(0, pertama.get(5, TimeUnit.SECONDS).jumlahDitambahkan());
        }
    }

    @Test
    void salinJadwalMemakaiCadanganLamaDanMencatatPelaku() throws Exception {
        var sumber = buatJadwal("JDL9081", "DPR0001", "SELESAI");
        var valid = buatPengiriman("PGR9081", sumber, "DITERIMA");
        valid.getSekolah().setKebutuhanPorsiHarian(130);
        valid.setJumlahPorsiDikirim(115);
        var lewati = buatPengiriman("PGR9082", sumber, "GAGAL");
        lewati.getSekolah().setStatus("NONAKTIF");
        buatPengiriman("PGR9083", sumber, "DIBATALKAN");
        buatPengiriman("PGR9088", sumber, "DITERIMA");
        var tanggal = WaktuDistribusi.hariIni().plusDays(2);
        when(menu.untukSekolah("DPR0001", "SKL9088", tanggal)).thenReturn(List.of());
        String payload = """
                {"tanggalDistribusi":"%s"}
                """.formatted(tanggal);
        mvc.perform(post("/api/jadwal/JDL9081/salin").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0002"))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/jadwal/JDL9081/salin").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001"))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.status").value("DRAF"))
                .andExpect(jsonPath("$.data.totalPorsiDialokasikan").value(145))
                .andExpect(jsonPath("$.data.pengiriman.length()").value(1))
                .andExpect(jsonPath("$.data.pengiriman[0].jumlahPorsiDikirim").value(145))
                .andExpect(jsonPath("$.data.dilewati[0].sekolahId").value("SKL9082"))
                .andExpect(jsonPath("$.data.dilewati[1].sekolahId").value("SKL9088"));
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, token("ADMIN", ""))
                        .param("dilakukanOleh", "AKN0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].statusBaru").value("DIJADWALKAN"))
                .andExpect(jsonPath("$.data.items[0].namaPelaku").value("Operator Uji"));
    }

    @Test
    void salinJadwalMenolakKekuranganTanpaMenyimpanJadwal() throws Exception {
        var sumber = buatJadwal("JDL9084", "DPR0001", "FINAL");
        var pengirimanSumber = buatPengiriman("PGR9084", sumber, "DIJADWALKAN");
        pengirimanSumber.getSekolah().setKebutuhanPorsiHarian(550);
        var tanggal = WaktuDistribusi.hariIni().plusDays(2);
        mvc.perform(post("/api/jadwal/JDL9084/salin").header(AUTHORIZATION, token("ADMIN", ""))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"tanggalDistribusi":"%s"}
                                """.formatted(tanggal)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Porsi tersedia kurang sebanyak 50 porsi"));
        assertFalse(jadwal.existsByDapurIdAndTanggalDistribusi("DPR0001", tanggal));
    }

    @Test
    void pembatalanJadwalMenampilkanPelakuPadaDetailDanAudit() throws Exception {
        var sumber = buatJadwal("JDL9085", "DPR0001", "DRAF");
        buatPengiriman("PGR9085", sumber, "DIJADWALKAN");
        String kepala = token("KEPALA_SPPG", "DPR0001");
        mvc.perform(put("/api/jadwal/batalkan").header(AUTHORIZATION, kepala)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"JDL9085","alasanPembatalan":"Dapur harus ditutup sementara"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(get("/api/pengiriman/PGR9085").header(AUTHORIZATION, kepala))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.riwayat[0].dilakukanOleh").value("AKN0001"))
                .andExpect(jsonPath("$.data.riwayat[0].namaPelaku").value("Operator Uji"));
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, kepala).param("pengirimanId", "PGR9085")
                        .param("dilakukanOleh", "AKN0001").param("sumber", "MANUAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].dilakukanOleh").value("AKN0001"));
    }

    @Test
    void kontrakInternalMemfilterPemetaanDanPengirimanTanpaKodeKonfirmasi() throws Exception {
        var sumber = buatJadwal("JDL9086", "DPR0001", "SELESAI");
        var tiba = buatPengiriman("PGR9086", sumber, "DITERIMA");
        tiba.setWaktuDiterima(WAKTU.plusHours(1));
        tiba.setMenuSiklusId("MNS0007");
        tiba.setKodeKonfirmasi("KODEUJI");
        buatPengiriman("PGR9087", sumber, "GAGAL");
        String key = "mbg3-internal-test-key";
        mvc.perform(get("/api/internal/pemetaan-sekolah").param("dapurId", "DPR0001"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/internal/pemetaan-sekolah").header("X-API-KEY", key)
                        .param("dapurId", "DPR0001").param("sekolahId", "SKL9086"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].sekolahId").value("SKL9086"))
                .andExpect(jsonPath("$.data[0].statusSekolah").value("AKTIF"));
        mvc.perform(get("/api/internal/pengiriman").header("X-API-KEY", key))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/internal/pengiriman").header("X-API-KEY", key).param("sekolahId", "SKL9086"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].sudahSampai").value(true))
                .andExpect(jsonPath("$.data[0].menuSiklusId").value("MNS0007"))
                .andExpect(jsonPath("$.data[0].waktuDiterima").exists())
                .andExpect(jsonPath("$.data[0].kodeKonfirmasi").doesNotHaveJsonPath());
        mvc.perform(get("/api/internal/pengiriman/PGR9087").header("X-API-KEY", key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sudahSampai").value(false))
                .andExpect(jsonPath("$.data.namaDapur").value(sumber.getDapur().getNamaDapur()));
    }

    @Test
    void perubahanDapurButuhAdminDanMenjagaKapasitasSertaJadwalAktif() throws Exception {
        buatJadwal("JDL9001", "DPR0001", "DRAF");
        String perubahan = """
                {"id":"DPR0001","namaDapur":"Dapur Bogor","alamat":"Bogor","wilayah":"Bogor",
                 "kapasitasProduksiHarian":499,"namaPenanggungJawab":"Petugas","telepon":"021123"}
                """;
        mvc.perform(put("/api/dapur/update").contentType(MediaType.APPLICATION_JSON).content(perubahan))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/dapur/update").header(AUTHORIZATION, token("KEPALA_SPPG", "DPR0001"))
                        .contentType(MediaType.APPLICATION_JSON).content(perubahan))
                .andExpect(status().isForbidden());
        String admin = token("ADMIN", "");
        mvc.perform(put("/api/dapur/update").header(AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON).content(perubahan))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/dapur/DPR0001/nonaktifkan").header(AUTHORIZATION, admin))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/dapur/DPR0002/nonaktifkan").header(AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NONAKTIF"));
    }

    @Test
    void beritaAcaraDanRealisasiMemakaiStatusAkhirDanCakupanDapur() throws Exception {
        var selesai = buatJadwal("JDL9001", "DPR0001", "SELESAI");
        var belum = buatJadwal("JDL9002", "DPR0002", "DRAF");
        var luarCakupan = buatJadwal("JDL9003", "DPR0003", "SELESAI");
        buatPengiriman("PGR9011", selesai, "GAGAL");
        buatPengiriman("PGR9012", selesai, "KEDALUWARSA");
        buatPengiriman("PGR9013", selesai, "DIBATALKAN");
        buatPengiriman("PGR9014", luarCakupan, "GAGAL");
        String kepala = token("KEPALA_SPPG", "DPR0001");
        mvc.perform(get("/api/jadwal/{id}/berita-acara", selesai.getId()).header(AUTHORIZATION, kepala))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pengiriman.length()").value(2))
                .andExpect(jsonPath("$.data.pengiriman[0].jumlahPorsiDiterima").value(0))
                .andExpect(jsonPath("$.data.pengiriman[1].jumlahPorsiDiterima").value(0))
                .andExpect(jsonPath("$.data.porsiTerbuang").value(200));
        mvc.perform(get("/api/jadwal/{id}/berita-acara", belum.getId()).header(AUTHORIZATION, token("ADMIN", "")))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/jadwal/{id}/berita-acara", luarCakupan.getId()).header(AUTHORIZATION, kepala))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/laporan/realisasi").header(AUTHORIZATION, kepala)
                        .param("dari", "2026-11-23").param("sampai", "2026-11-23"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dari").value("2026-11-23"))
                .andExpect(jsonPath("$.data.sampai").value("2026-11-23"))
                .andExpect(jsonPath("$.data.totalPengiriman").value(2))
                .andExpect(jsonPath("$.data.items[0].sekolahId").value("SKL9011"))
                .andExpect(jsonPath("$.data.items[0].jumlahPengiriman").value(1))
                .andExpect(jsonPath("$.data.porsiTerbuang").value(200));
        mvc.perform(get("/api/laporan/realisasi").header(AUTHORIZATION, kepala).param("dapurId", "DPR0003"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/laporan/realisasi").header(AUTHORIZATION, kepala).param("dari", "2026-11-24"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.porsiTerbuang").value(0));
        mvc.perform(get("/api/laporan/realisasi").header(AUTHORIZATION, kepala)
                        .param("dari", "2026-11-24").param("sampai", "2026-11-23"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void auditTerurutDibatasiDapurDanMenolakPerubahan() throws Exception {
        var dalam = buatPengiriman("PGR9011", buatJadwal("JDL9001", "DPR0001", "SELESAI"), "GAGAL");
        var luar = buatPengiriman("PGR9012", buatJadwal("JDL9002", "DPR0002", "SELESAI"), "GAGAL");
        buatRiwayat("RSP9011", dalam, WAKTU);
        buatRiwayat("RSP9012", dalam, WAKTU.plusHours(1));
        buatRiwayat("RSP9013", luar, WAKTU.plusHours(2));
        String kepala = token("KEPALA_SPPG", "DPR0001");
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, kepala))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].id").value("RSP9012"))
                .andExpect(jsonPath("$.data.items[1].id").value("RSP9011"));
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, kepala).param("dari", "invalid"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/riwayat").header(AUTHORIZATION, kepala)).andExpect(status().isMethodNotAllowed());
        mvc.perform(patch("/api/riwayat").header(AUTHORIZATION, kepala)).andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/api/riwayat").header(AUTHORIZATION, kepala)).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void tokenOperatorMembatasiDaftarKonfirmasiDanTidakMembocorkanKode() throws Exception {
        var milik = buatPengiriman("PGR9011", buatJadwal("JDL9001", "DPR0001", "FINAL"), "DALAM_PERJALANAN");
        var lain = buatPengiriman("PGR9012", buatJadwal("JDL9002", "DPR0002", "FINAL"), "DALAM_PERJALANAN");
        var sekolahKedua = buatPengiriman("PGR9058", milik.getJadwal(), "DALAM_PERJALANAN");
        milik.getSekolah().setOperatorSekolahId("AKN0001");
        sekolahKedua.getSekolah().setOperatorSekolahId("AKN0001");
        milik.setKodeKonfirmasi("ABC123");
        lain.setKodeKonfirmasi("ABC123");
        buatRiwayat("RSP9058", milik, WAKTU.minusHours(1));
        var operator = token("OPERATOR_SEKOLAH", "");
        var kepala = token("KEPALA_SPPG", "DPR0001");

        mvc.perform(get("/api/pengiriman")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/pengiriman").header(AUTHORIZATION, operator).param("sekolahId", "SKL9012"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", containsInAnyOrder("PGR9011", "PGR9058")))
                .andExpect(jsonPath("$.data[0].kodeKonfirmasi").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.data[1].kodeKonfirmasi").doesNotHaveJsonPath());
        mvc.perform(get("/api/pengiriman/PGR9058").header(AUTHORIZATION, operator)).andExpect(status().isOk());
        mvc.perform(get("/api/pengiriman/PGR9012").header(AUTHORIZATION, operator)).andExpect(status().isForbidden());
        mvc.perform(get("/api/pengiriman/PGR9012").header(AUTHORIZATION, kepala)).andExpect(status().isForbidden());
        mvc.perform(get("/api/sekolah/SKL9012").header(AUTHORIZATION, operator)).andExpect(status().isForbidden());
        mvc.perform(get("/api/pengiriman/PGR9011").header(AUTHORIZATION, token("KOORDINATOR_BGN", "")))
                .andExpect(jsonPath("$.data.kodeKonfirmasi").doesNotHaveJsonPath());
        mvc.perform(get("/api/internal/dapur").header(AUTHORIZATION, operator)).andExpect(status().isUnauthorized());

        mvc.perform(post("/api/konfirmasi/cek").header(AUTHORIZATION, kepala)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"PGR9011","kodeKonfirmasi":"abc123"}
                                """)).andExpect(status().isForbidden());
        mvc.perform(post("/api/konfirmasi/cek").header(AUTHORIZATION, operator)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"PGR9012","kodeKonfirmasi":"abc123"}
                                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("ID atau kode konfirmasi tidak valid"));
        mvc.perform(put("/api/konfirmasi").header(AUTHORIZATION, operator)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"PGR9011","kodeKonfirmasi":"abc123","waktuDiterima":"2026-11-23T14:00:00+07:00",
                                 "jenisKonfirmasi":"TERIMA","jumlahPorsiDiterima":100,"kondisiPenerimaan":"BAIK",
                                 "diubahOleh":"bukan-pelaku"}
                                """)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.namaPenerimaSekolah").value("Operator Uji"))
                .andExpect(jsonPath("$.data.kodeKonfirmasi").doesNotHaveJsonPath());
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, kepala).param("pengirimanId", "PGR9011"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].id", matchesPattern("RPG[0-9]{4,}")))
                .andExpect(jsonPath("$.data.items[0].diubahOleh").value("AKN0001"))
                .andExpect(jsonPath("$.data.items[0].peranPengubah").value("OPERATOR_SEKOLAH"))
                .andExpect(jsonPath("$.data.items[1].id").value("RSP9058"));
    }

    @Test
    void penugasanOperatorDisinkronTanpaMengubahDistribusiLokal() throws Exception {
        var pengiriman = buatPengiriman("PGR9011", buatJadwal("JDL9001", "DPR0001", "FINAL"), "DALAM_PERJALANAN");
        var payload = """
                {"id":"SKL9011","npsn":"43219011","namaSekolah":"Sekolah MBG2","jenjang":"sma/smk","alamat":"Bogor",
                 "statusMitra":"AKTIF","operatorSekolahId":"AKN0001","updatedAt":"2026-11-24T10:00:00+07:00"}
                """;
        mvc.perform(post("/api/internal/sync/sekolah").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/internal/sync/sekolah").header("X-API-KEY", "mbg3-internal-test-key")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk());
        mvc.perform(get("/api/sekolah/{id}", pengiriman.getSekolah().getId())
                        .header(AUTHORIZATION, token("OPERATOR_SEKOLAH", "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.namaSekolah").value("Sekolah MBG2"))
                .andExpect(jsonPath("$.data.jenjang").value("SMA_SMK"))
                .andExpect(jsonPath("$.data.dapurId").value("DPR0001"))
                .andExpect(jsonPath("$.data.kebutuhanPorsiHarian").value(100));
    }

    @Test
    void sinkronSekolahMenolakJenjangDiLuarEnum() throws Exception {
        mvc.perform(post("/api/internal/sync/sekolah").header("X-API-KEY", "mbg3-internal-test-key")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":"SKL9099","npsn":"43219099","namaSekolah":"Sekolah MBG2",
                                 "jenjang":"TIDAK_VALID","alamat":"Bogor","statusMitra":"AKTIF",
                                 "updatedAt":"2026-11-24T10:00:00+07:00"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Jenjang sekolah harus SD, SMP, atau SMA_SMK"));
        mvc.perform(get("/api/sekolah/SKL9099").header(AUTHORIZATION, token("ADMIN", "")))
                .andExpect(status().isNotFound());
    }

    @Test
    void petugasMembuatJadwalDanFilterMenampilkanJumlahSekolahTeralokasi() throws Exception {
        String petugas = token("PETUGAS_SPPG", "DPR0001");
        LocalDate tanggal = WaktuDistribusi.hariIni().plusDays(2);
        String response = mvc.perform(json(post("/api/jadwal/create"), petugas, """
                {"dapurId":"DPR0001","tanggalDistribusi":"%s","totalPorsiTersedia":200}
                """.formatted(tanggal)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.data.status").value("DRAF"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(response, "$.data.id");
        var rencana = jadwal.findById(id).orElseThrow();
        buatPengiriman("PGR9041", rencana, "DIJADWALKAN");
        buatPengiriman("PGR9042", rencana, "DIBATALKAN");

        mvc.perform(get("/api/jadwal").header(AUTHORIZATION, petugas)
                        .param("dapurId", "DPR0001").param("q", "bogor").param("status", "draf")
                        .param("tanggal", tanggal.toString()).param("dari", tanggal.minusDays(1).toString())
                        .param("sampai", tanggal.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(id))
                .andExpect(jsonPath("$.data[0].jumlahSekolahTeralokasi").value(1));
        mvc.perform(get("/api/jadwal").header(AUTHORIZATION, petugas).param("q", "tidak cocok"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get("/api/jadwal").header(AUTHORIZATION, petugas).param("dapurId", "DPR0002"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/jadwal").header(AUTHORIZATION, petugas)
                        .param("dari", tanggal.toString()).param("sampai", tanggal.minusDays(1).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tanggal dari tidak boleh setelah tanggal sampai"));
        mvc.perform(json(post("/api/jadwal/create"), petugas, """
                {"dapurId":"DPR0001","tanggalDistribusi":"%s","totalPorsiTersedia":200}
                """.formatted(tanggal)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Jadwal untuk dapur dan tanggal tersebut sudah ada"));
    }

    @ParameterizedTest
    @CsvSource({
            "-1, 200, 400, Tanggal distribusi tidak boleh di masa lalu",
            "1, 0, 400, totalPorsiTersedia harus lebih dari 0",
            "1, 1001, 409, melebihi kapasitas produksi harian dapur"
    })
    void jadwalBaruMenolakTanggalDanPorsiDiLuarBatas(int offset, int porsi, int kode, String pesan)
            throws Exception {
        mvc.perform(json(post("/api/jadwal/create"), token("PETUGAS_SPPG", "DPR0001"), """
                {"dapurId":"DPR0001","tanggalDistribusi":"%s","totalPorsiTersedia":%d}
                """.formatted(WaktuDistribusi.hariIni().plusDays(offset), porsi)))
                .andExpect(status().is(kode)).andExpect(jsonPath("$.message", containsString(pesan)));
    }

    @Test
    void keberangkatanMenerbitkanKodeDanKonfirmasiSebagianMenuntaskanJadwal() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "DRAF");
        var alokasi = buatPengiriman("PGR9041", rencana, "DIJADWALKAN");
        alokasi.getSekolah().setOperatorSekolahId("AKN0001");
        String petugas = token("PETUGAS_SPPG", "DPR0001");
        String kepala = token("KEPALA_SPPG", "DPR0001");
        String berangkat = """
                {"id":"PGR9041","kurirId":"KR0001","waktuBerangkat":"%s"}
                """;

        mvc.perform(json(put("/api/pengiriman/berangkat"), petugas, berangkat.formatted(WAKTU)))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/jadwal/JDL9041/finalisasi").header(AUTHORIZATION, kepala))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("FINAL"));
        assertEquals("MNS0002", alokasi.getMenuSiklusId());
        mvc.perform(get("/api/kurir").header(AUTHORIZATION, petugas))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value("KR0001"));
        mvc.perform(json(put("/api/pengiriman/berangkat"), petugas, berangkat.formatted(WAKTU.plusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tanggal waktuBerangkat harus sama dengan tanggal distribusi jadwal"));
        String response = mvc.perform(json(put("/api/pengiriman/berangkat"), petugas, berangkat.formatted(WAKTU)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DALAM_PERJALANAN"))
                .andExpect(jsonPath("$.data.kodeKonfirmasi", matchesPattern("[A-Z0-9]{6}")))
                .andExpect(jsonPath("$.data.namaKurir").value("Andi Saputra"))
                .andReturn().getResponse().getContentAsString();
        String kode = JsonPath.read(response, "$.data.kodeKonfirmasi");
        assertEquals(WAKTU.plusHours(4), alokasi.getBatasWaktuTiba());

        mvc.perform(get("/api/pengiriman/antrian-konfirmasi").header(AUTHORIZATION, kepala))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].id").value("PGR9041"))
                .andExpect(jsonPath("$.data[0].kurir").value("Andi Saputra"));
        String operator = token("OPERATOR_SEKOLAH", "");
        mvc.perform(json(post("/api/konfirmasi/cek"), operator,
                        """
                        {"id":"PGR9041","kodeKonfirmasi":"%s"}
                        """.formatted(kode.toLowerCase(java.util.Locale.ROOT))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value("PGR9041"))
                .andExpect(jsonPath("$.data.kodeKonfirmasi").doesNotHaveJsonPath());
        mvc.perform(json(put("/api/konfirmasi"), operator, """
                {"id":"PGR9041","kodeKonfirmasi":"%s","waktuDiterima":"%s","jenisKonfirmasi":"TERIMA",
                 "jumlahPorsiDiterima":80,"kondisiPenerimaan":"Sebagian Rusak","catatanPenerimaan":"20 porsi rusak"}
                """.formatted(kode, WAKTU.plusHours(2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DITERIMA_SEBAGIAN"))
                .andExpect(jsonPath("$.data.jumlahPorsiDiterima").value(80))
                .andExpect(jsonPath("$.data.kodeKonfirmasi").doesNotHaveJsonPath());
        assertEquals("SELESAI", rencana.getStatus());
        mvc.perform(get("/api/pengiriman/antrian-konfirmasi").header(AUTHORIZATION, kepala))
                .andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(json(post("/api/konfirmasi/cek"), operator,
                        """
                        {"id":"PGR9041","kodeKonfirmasi":"%s"}
                        """.formatted(kode)))
                .andExpect(status().isConflict());
    }

    @Test
    void konfirmasiMelewatiBatasWaktuMencatatSeluruhPorsiTerbuang() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "FINAL");
        var alokasi = buatPengiriman("PGR9041", rencana, "DALAM_PERJALANAN");
        alokasi.getSekolah().setOperatorSekolahId("AKN0001");
        alokasi.setKodeKonfirmasi("UJI123");

        mvc.perform(json(put("/api/konfirmasi"), token("OPERATOR_SEKOLAH", ""), """
                {"id":"PGR9041","kodeKonfirmasi":"UJI123","waktuDiterima":"%s",
                 "namaPenerimaSekolah":"Penerima Uji"}
                """.formatted(WAKTU.plusHours(4).plusMinutes(1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("KEDALUWARSA"))
                .andExpect(jsonPath("$.data.jumlahPorsiDiterima").value(0))
                .andExpect(jsonPath("$.data.riwayat[0].keterangan", containsString("241 menit")));
        assertEquals("SELESAI", rencana.getStatus());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            -1 | TERIMA | 100 | BAIK | Waktu diterima tidak boleh lebih awal daripada waktu berangkat
            1 | TERIMA | 100 | TIDAK_DIKENAL | Kondisi penerimaan tidak valid
            1 | TOLAK | 0 | RUSAK | Catatan penerimaan wajib diisi jika pengiriman ditolak
            1 | TERIMA | 101 | BAIK | Jumlah diterima di luar rentang
            1 | TERIMA | 100 | RUSAK | Kondisi Rusak hanya dapat digunakan jika penerimaan ditolak
            1 | TERIMA | 80 | SEBAGIAN_RUSAK | Catatan penerimaan wajib diisi untuk penerimaan sebagian
            1 | RAGU | 100 | BAIK | jenisKonfirmasi harus TERIMA atau TOLAK
            """)
    void konfirmasiMenolakWaktuDanRincianYangTidakValid(int menit, String jenis, int jumlah, String kondisi,
            String pesan) throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "FINAL");
        var alokasi = buatPengiriman("PGR9041", rencana, "DALAM_PERJALANAN");
        alokasi.getSekolah().setOperatorSekolahId("AKN0001");
        alokasi.setKodeKonfirmasi("UJI123");
        mvc.perform(json(put("/api/konfirmasi"), token("OPERATOR_SEKOLAH", ""), """
                {"id":"PGR9041","kodeKonfirmasi":"UJI123","waktuDiterima":"%s","jenisKonfirmasi":"%s",
                 "jumlahPorsiDiterima":%d,"kondisiPenerimaan":"%s"}
                """.formatted(WAKTU.plusMinutes(menit), jenis, jumlah, kondisi)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(pesan));
        assertEquals("DALAM_PERJALANAN", alokasi.getStatus());
        assertEquals("FINAL", rencana.getStatus());
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String token, String content) {
        return request.header(AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON).content(content);
    }

    @Test
    void pembatalanAlokasiMengembalikanPorsiDanTidakDapatDiulang() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "DRAF");
        var alokasi = buatPengiriman("PGR9041", rencana, "DIJADWALKAN");
        rencana.setTotalPorsiDialokasikan(100);
        String petugas = token("PETUGAS_SPPG", "DPR0001");
        mvc.perform(delete("/api/pengiriman/PGR9041/batalkan").header(AUTHORIZATION, petugas))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DIBATALKAN"))
                .andExpect(jsonPath("$.data.riwayat[0].keterangan").value("Alokasi dibatalkan"));
        assertEquals(0, rencana.getTotalPorsiDialokasikan());
        mvc.perform(delete("/api/pengiriman/PGR9041/batalkan").header(AUTHORIZATION, petugas))
                .andExpect(status().isConflict());
        mvc.perform(json(put("/api/pengiriman/update"), petugas, """
                {"id":"PGR9041","jumlahPorsiDikirim":100}
                """)).andExpect(status().isConflict());
        mvc.perform(json(put("/api/pengiriman/gagal"), petugas, """
                {"id":"PGR9041","alasan":"Kendaraan mogok"}
                """)).andExpect(status().isConflict());
        assertEquals("DIBATALKAN", alokasi.getStatus());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            FINAL | SKL9041 | 100 | 409 | Alokasi hanya dapat ditambahkan pada jadwal Draf
            DRAF | SKL9041 | 100 | 409 | Sekolah sudah dialokasikan pada jadwal ini
            DRAF | SKL9042 | 99  | 400 | Jumlah porsi dikirim tidak boleh kurang dari kebutuhan sekolah
            DRAF | SKL9042 | 401 | 409 | Alokasi melebihi sisa porsi jadwal
            DRAF | SKL9999 | 100 | 404 | Sekolah tidak ditemukan
            """)
    void tambahAlokasiMenolakPerubahanYangMelanggarAturan(String statusJadwal, String sekolahId, int porsi,
            int kode, String pesan) throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", statusJadwal);
        buatPengiriman("PGR9041", rencana, "DIJADWALKAN");
        buatPengiriman("PGR9042", rencana, "DIBATALKAN");
        rencana.setTotalPorsiDialokasikan(100);
        mvc.perform(json(post("/api/pengiriman/create"), token("ADMIN", ""), """
                {"jadwalId":"JDL9041","sekolahId":"%s","jumlahPorsiDikirim":%d}
                """.formatted(sekolahId, porsi)))
                .andExpect(status().is(kode)).andExpect(jsonPath("$.message").value(pesan));
    }

    @Test
    void jadwalFinalMenolakEditGenerateDanFinalisasiUlangSertaMenjagaPengirimanBerangkat() throws Exception {
        var finalisasi = buatJadwal("JDL9041", "DPR0001", "FINAL");
        buatPengiriman("PGR9041", finalisasi, "DALAM_PERJALANAN");
        var selesai = buatJadwal("JDL9042", "DPR0002", "SELESAI");
        var kosong = buatJadwal("JDL9043", "DPR0003", "DRAF");
        String kepala = token("KEPALA_SPPG", "DPR0001");
        String petugas = token("PETUGAS_SPPG", "DPR0001");
        mvc.perform(post("/api/jadwal/JDL9041/generate-alokasi").header(AUTHORIZATION, petugas))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/jadwal/JDL9041/finalisasi").header(AUTHORIZATION, kepala))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/jadwal/JDL9043/finalisasi").header(AUTHORIZATION, token("KEPALA_SPPG", "DPR0003")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Jadwal harus memiliki minimal satu alokasi sebelum finalisasi"));
        mvc.perform(json(put("/api/jadwal/update"), petugas, """
                {"id":"JDL9041","totalPorsiTersedia":200}
                """)).andExpect(status().isConflict());
        String batal = """
                {"id":"%s","alasanPembatalan":"Alasan uji"}
                """;
        mvc.perform(json(put("/api/jadwal/batalkan"), kepala, batal.formatted(finalisasi.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("sudah diberangkatkan")));
        mvc.perform(json(put("/api/jadwal/batalkan"), token("KEPALA_SPPG", "DPR0002"), batal.formatted(selesai.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("SELESAI")));
        assertEquals("DRAF", kosong.getStatus());
        assertEquals("FINAL", finalisasi.getStatus());
    }

    @ParameterizedTest
    @CsvSource({"0, 400", "99, 400", "1001, 409"})
    void ubahJadwalMembatasiKapasitasDanMenjagaPorsiTeralokasi(int porsi, int kode) throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "DRAF");
        rencana.setTotalPorsiDialokasikan(100);
        mvc.perform(json(put("/api/jadwal/update"), token("PETUGAS_SPPG", "DPR0001"), """
                {"id":"JDL9041","totalPorsiTersedia":%d}
                """.formatted(porsi))).andExpect(status().is(kode));
        assertEquals(500, rencana.getTotalPorsiTersedia());
    }

    @Test
    void dapurBaruBisaDiubahDanMunculDalamKontrakKompatibilitasMbg4() throws Exception {
        String admin = token("ADMIN", "");
        mvc.perform(get("/api/dapur/izin").header(AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(true));
        mvc.perform(get("/api/dapur/izin").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));
        mvc.perform(get("/api/dapur").header(AUTHORIZATION, token("PETUGAS_SPPG", "DPR0001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", containsInAnyOrder("DPR0001")));
        String response = mvc.perform(json(post("/api/dapur/create"), admin, """
                {"namaDapur":"Dapur Uji","alamat":"Jl. Uji","wilayah":"Bogor","kapasitasProduksiHarian":300,
                 "namaPenanggungJawab":"Petugas Uji","telepon":"02111122"}
                """)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(response, "$.data.id");
        mvc.perform(json(put("/api/dapur/update"), admin, """
                {"id":"%s","namaDapur":"Dapur Uji Baru","alamat":"Jl. Baru","wilayah":"Bogor",
                 "kapasitasProduksiHarian":250,"namaPenanggungJawab":"Petugas Uji","telepon":"02111122"}
                """.formatted(id))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kapasitasProduksiHarian").value(250));
        mvc.perform(get("/api/dapur/" + id).header(AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.namaDapur").value("Dapur Uji Baru"));
        mvc.perform(get("/api/internal/compat/mbg4/api/internal/dapur")
                        .header("X-API-KEY", "mbg3-internal-test-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].namaDapur", containsInAnyOrder("Dapur Uji Baru")))
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].alamat", containsInAnyOrder("Jl. Baru")));
        mvc.perform(delete("/api/dapur/" + id + "/nonaktifkan").header(AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("NONAKTIF"));
        mvc.perform(delete("/api/dapur/" + id + "/nonaktifkan").header(AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("NONAKTIF"));
        mvc.perform(json(post("/api/jadwal/create"), token("PETUGAS_SPPG", id), """
                {"dapurId":"%s","tanggalDistribusi":"%s","totalPorsiTersedia":200}
                """.formatted(id, WaktuDistribusi.hariIni().plusDays(1))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("Dapur nonaktif")));
    }

    @Test
    void filterPengirimanDanBerandaOperatorHanyaMenghitungSekolahYangDitugaskan() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "FINAL");
        rencana.setTanggalDistribusi(WaktuDistribusi.hariIni());
        var berjalan = buatPengiriman("PGR9041", rencana, "DALAM_PERJALANAN");
        berjalan.getSekolah().setOperatorSekolahId("AKN0001");
        var diterima = buatPengiriman("PGR9042", rencana, "DITERIMA");
        diterima.setJumlahPorsiDiterima(100);
        diterima.getSekolah().setOperatorSekolahId("AKN0001");
        buatPengiriman("PGR9043", rencana, "DALAM_PERJALANAN");
        String operator = token("OPERATOR_SEKOLAH", "");
        mvc.perform(get("/api/pengiriman").header(AUTHORIZATION, operator)
                        .param("status", "dalam_perjalanan").param("dapurId", "DPR0001").param("q", "sekolah"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", containsInAnyOrder("PGR9041")));
        mvc.perform(get("/api/home").header(AUTHORIZATION, operator))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.jadwalHariIni").value(1))
                .andExpect(jsonPath("$.data.dalamPerjalanan").value(1))
                .andExpect(jsonPath("$.data.successRateBulanIni").value(100.0));
        String admin = token("ADMIN", "");
        mvc.perform(get("/api/pengiriman/statistik").header(AUTHORIZATION, admin)
                        .param("period", "MINGGUAN").param("year", "2026"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/pengiriman/statistik").header(AUTHORIZATION, admin).param("year", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sekolahBisaDitugaskanDanDicariDenganNpsnTanpaMengubahIdentitas() throws Exception {
        var data = new Sekolah("SKL9041", null, "43219041", "Sekolah Uji", "SD", "Bogor",
                null, null, null, "AKTIF", WAKTU, WAKTU);
        sekolah.save(data);
        String kepala = token("KEPALA_SPPG", "DPR0001");
        mvc.perform(json(put("/api/sekolah/update"), kepala, """
                {"id":"SKL9041","dapurId":"DPR0001","kebutuhanPorsiHarian":100,
                 "namaKontak":"Kontak Uji","teleponKontak":"021123"}
                """)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dapurId").value("DPR0001"))
                .andExpect(jsonPath("$.data.teleponKontak").value("021123"));
        mvc.perform(get("/api/sekolah").header(AUTHORIZATION, kepala)
                        .param("dapurId", "DPR0001").param("q", "43219041").param("jenjang", "sd"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].namaSekolah", containsInAnyOrder("Sekolah Uji")));
        mvc.perform(json(put("/api/sekolah/update"), token("KEPALA_SPPG", "DPR0002"), """
                {"id":"SKL9041","namaKontak":"Bukan penanggung jawab"}
                """)).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            NONAKTIF | DPR0001 | 100 | 409 | Sekolah nonaktif tidak dapat dikonfigurasi
            AKTIF | DPR9999 | 100 | 404 | Dapur DPR9999 tidak ditemukan
            AKTIF | DPR0001 | 0 | 400 | Kebutuhan porsi harus lebih dari 0
            AKTIF | DPR0001 | 1001 | 409 | Kebutuhan porsi melebihi kapasitas produksi dapur
            AKTIF | DPR0002 | 100 | 409 | Dapur nonaktif tidak dapat menerima penugasan sekolah
            """)
    void konfigurasiSekolahMenolakStatusDanKapasitasYangTidakSesuai(String statusSekolah, String dapurId,
            int porsi, int kode, String pesan) throws Exception {
        sekolah.save(new Sekolah("SKL9041", null, "43219041", "Sekolah Uji", "SD", "Bogor",
                null, null, null, statusSekolah, WAKTU, WAKTU));
        dapur.findById("DPR0002").orElseThrow().setStatus("NONAKTIF");
        mvc.perform(json(put("/api/sekolah/update"), token("ADMIN", ""), """
                {"id":"SKL9041","dapurId":"%s","kebutuhanPorsiHarian":%d}
                """.formatted(dapurId, porsi)))
                .andExpect(status().is(kode)).andExpect(jsonPath("$.message").value(pesan));
    }

    @Test
    void sekolahDenganPengirimanAktifTidakBisaDipindahDapur() throws Exception {
        var pengiriman = buatPengiriman("PGR9041", buatJadwal("JDL9041", "DPR0001", "FINAL"), "DALAM_PERJALANAN");
        mvc.perform(json(put("/api/sekolah/update"), token("ADMIN", ""), """
                {"id":"SKL9041","dapurId":"DPR0002"}
                """)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("masih memiliki pengiriman")));
        assertEquals("DPR0001", pengiriman.getSekolah().getDapur().getId());
    }

    @Test
    void sinkronBerkalaMemakaiKursorDanMempertahankanReplikaSaatMbg2Gagal() {
        var pertama = new SekolahMbg2("SKL9041", "43219041", "SD Uji", "SD", "Bogor",
                "AKTIF", null, WAKTU, null, null, null, null, null);
        var revisi = new SekolahMbg2("SKL9041", "43219041", "SD Uji Baru", "SD", "Bogor",
                "AKTIF", null, WAKTU.plusHours(1), null, null, null, null, null);
        when(sekolahClient.configured()).thenReturn(true);
        when(sekolahClient.fetch(isNull())).thenReturn(List.of(pertama));
        when(sekolahClient.fetch(argThat(waktu -> waktu != null && waktu.isEqual(WAKTU))))
                .thenReturn(List.of(revisi));
        when(sekolahClient.fetch(argThat(waktu -> waktu != null && waktu.isEqual(WAKTU.plusHours(1)))))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MBG2 tidak tersedia"));
        var denganSeeder = new SinkronSekolahService(sekolahClient, sekolah, transaksi, kunci, jadwal,
                pengiriman, riwayatService, dapur, true);

        denganSeeder.saatStartup();
        var hasilAwal = sekolah.findById("SKL9041").orElseThrow();
        assertEquals("DPR0001", hasilAwal.getDapur().getId());
        assertEquals(100, hasilAwal.getKebutuhanPorsiHarian());
        denganSeeder.berkala();
        assertEquals("SD Uji Baru", sekolahService.get("SKL9041").namaSekolah());

        var hasilLama = denganSeeder.terapkan(List.of(pertama));
        assertEquals(0, hasilLama.jumlahDiperbarui());
        denganSeeder.berkala();
        assertEquals("SD Uji Baru", sekolah.findById("SKL9041").orElseThrow().getNamaSekolah());
    }

    @Test
    void sinkronManualMengembalikanRingkasanDanMenolakStatusMitraAsing() throws Exception {
        when(sekolahClient.fetch(isNull())).thenReturn(List.of(
                new SekolahMbg2("SKL9041", "43219041", "SD Uji", "SD", "Bogor", "AKTIF",
                        null, WAKTU, null, null, null, null, null)));
        mvc.perform(post("/api/sekolah/sinkron").header(AUTHORIZATION, token("ADMIN", "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.jumlahDitambahkan").value(1))
                .andExpect(jsonPath("$.data.waktuSinkron").isString());
        mvc.perform(post("/api/internal/sync/sekolah").header("X-API-KEY", "mbg3-internal-test-key")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"SKL9041","npsn":"43219041","namaSekolah":"SD Uji","jenjang":"SD",
                         "statusMitra":"MENUNGGU","updatedAt":"2026-11-24T10:00:00+07:00"}
                        """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Status mitra sekolah harus AKTIF atau NONAKTIF"));
        assertEquals("AKTIF", sekolah.findById("SKL9041").orElseThrow().getStatus());
    }

    @Test
    void salinJadwalMencatatAlasanSaatAlokasiTidakMemenuhiSyarat() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "DRAF");
        var bedaDapur = buatPengiriman("PGR9041", rencana, "DIJADWALKAN").getSekolah();
        bedaDapur.setDapur(dapur.findById("DPR0002").orElseThrow());
        buatPengiriman("PGR9042", rencana, "DIJADWALKAN").getSekolah().setKebutuhanPorsiHarian(null);
        buatPengiriman("PGR9043", rencana, "DIJADWALKAN").getSekolah().setStatus("NONAKTIF");
        LocalDate tujuan = WaktuDistribusi.hariIni().plusDays(1);
        when(menu.untukSekolah("DPR0001", "SKL9044", tujuan)).thenReturn(List.of());
        buatPengiriman("PGR9044", rencana, "DIJADWALKAN");

        mvc.perform(json(post("/api/jadwal/JDL9041/salin"), token("ADMIN", ""), """
                {"tanggalDistribusi":"%s"}
                """.formatted(tujuan))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.pengiriman").isEmpty())
                .andExpect(jsonPath("$.data.dilewati[*].alasan", containsInAnyOrder(
                        "Sekolah tidak terdaftar pada dapur jadwal", "Sekolah belum memiliki kebutuhan porsi",
                        "Sekolah NONAKTIF", "Tidak ada Menu Siklus DISETUJUI yang sesuai")));
    }

    @Test
    void jadwalMencariMenuPerSekolahSaatMbg1TidakMendukungFilterDapur() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "DRAF");
        buatPengiriman("PGR9041", rencana, "DIJADWALKAN");
        LocalDate tanggal = WaktuDistribusi.hariIni().plusDays(1);
        when(menu.untukDapur("DPR0001", tanggal)).thenReturn(Optional.empty());
        String body = """
                {"dapurId":"DPR0001","tanggalDistribusi":"%s","totalPorsiTersedia":200}
                """;
        String petugas = token("PETUGAS_SPPG", "DPR0001");
        mvc.perform(json(post("/api/jadwal/create"), petugas, body.formatted(tanggal)))
                .andExpect(status().isCreated());
        verify(menu).untukSekolah("DPR0001", "SKL9041", tanggal);

        LocalDate tanpaMenu = tanggal.plusDays(1);
        when(menu.untukDapur("DPR0001", tanpaMenu)).thenReturn(Optional.of(List.of()));
        mvc.perform(json(post("/api/jadwal/create"), petugas, body.formatted(tanpaMenu)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Tidak ada Menu Siklus DISETUJUI")));
    }

    @Test
    void alokasiMemilihIdMenuValidTerkecilDanMengabaikanMenuYangTidakCocok() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "DRAF");
        var sekolah = buatPengiriman("PGR9041", rencana, "DIBATALKAN").getSekolah();
        LocalDate tanggal = rencana.getTanggalDistribusi();
        when(menu.untukSekolah("DPR0001", sekolah.getId(), tanggal)).thenReturn(List.of(
                new MenuClient.Menu(null, "DISETUJUI", "DPR0001", sekolah.getId(), tanggal, "SD"),
                new MenuClient.Menu(" ", "DISETUJUI", "DPR0001", sekolah.getId(), tanggal, "SD"),
                new MenuClient.Menu("MNS0001", "Review", "DPR0001", sekolah.getId(), tanggal, "SD"),
                new MenuClient.Menu("MNS0002", "DISETUJUI", "DPR0002", sekolah.getId(), tanggal, "SD"),
                new MenuClient.Menu("MNS0003", "DISETUJUI", "DPR0001", "SKL9999", tanggal, "SD"),
                new MenuClient.Menu("MNS0004", "DISETUJUI", "DPR0001", sekolah.getId(), tanggal.minusDays(1), "SD"),
                new MenuClient.Menu("MNS0005", "DISETUJUI", "DPR0001", sekolah.getId(), tanggal, "SMP"),
                new MenuClient.Menu("MNS0020", "DISETUJUI", "DPR0001", sekolah.getId(), tanggal, "SD"),
                new MenuClient.Menu("MNS0010", "Disetujui", null, null, null, null)));

        mvc.perform(json(post("/api/pengiriman/create"), token("ADMIN", ""), """
                {"jadwalId":"JDL9041","sekolahId":"SKL9041","jumlahPorsiDikirim":100}
                """)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.menuSiklusId").value("MNS0010"));
    }

    @Test
    void laporanInternalMemfilterSekolahDanMendukungPeriodeBulanAtauTotalSaja() throws Exception {
        var rencana = buatJadwal("JDL9041", "DPR0001", "SELESAI");
        var p = buatPengiriman("PGR9041", rencana, "DITERIMA");
        p.setJumlahPorsiDiterima(90);
        buatPengiriman("PGR9042", rencana, "GAGAL");
        String endpoint = "/api/internal/realisasi-porsi";
        String key = "mbg3-internal-test-key";
        mvc.perform(get(endpoint).header("X-API-KEY", key).param("sekolahId", "SKL9041").param("groupBy", "BULAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.porsiDiterima").value(90))
                .andExpect(jsonPath("$.data.kelompok[0].key").value("2026-11"));
        mvc.perform(get(endpoint).header("X-API-KEY", key).param("groupBy", "SEKOLAH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kelompok[*].key", containsInAnyOrder("SKL9041", "SKL9042")));
        mvc.perform(get(endpoint).header("X-API-KEY", key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.porsiDikirim").value(200))
                .andExpect(jsonPath("$.data.kelompok").isEmpty());
    }

    @Test
    void auditMendukungJamTepatDanMenolakBatasAtauPaginasiTidakValid() throws Exception {
        var p = buatPengiriman("PGR9041", buatJadwal("JDL9041", "DPR0001", "SELESAI"), "GAGAL");
        buatRiwayat("RPG9041", p, WAKTU);
        String admin = token("ADMIN", "");
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, admin)
                        .param("dari", WAKTU.toString()).param("sampai", WAKTU.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].id").value("RPG9041"));
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, admin)
                        .param("dari", "2026-11-24").param("sampai", "2026-11-23"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/riwayat").header(AUTHORIZATION, admin).param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sinkronGagalTakTerdugaMengirimPesanUmum() throws Exception {
        when(sekolahClient.fetch(isNull())).thenThrow(new UnsupportedOperationException("detail penyedia"));
        mvc.perform(post("/api/sekolah/sinkron").header(AUTHORIZATION, token("ADMIN", "")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Terjadi kesalahan internal"));
    }

    @Test
    void perubahanJadwalDanPengirimanMenolakFieldYangTidakDiisi() throws Exception {
        String admin = token("ADMIN", "");
        String petugas = token("PETUGAS_SPPG", "DPR0001");
        buatJadwal("JDL9041", "DPR0001", "DRAF");
        mvc.perform(json(post("/api/jadwal/JDL9041/salin"), admin, "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("tanggalDistribusi wajib diisi"));
        mvc.perform(json(put("/api/jadwal/update"), petugas, """
                {"id":"JDL9041"}
                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("totalPorsiTersedia wajib diisi"));
        mvc.perform(json(post("/api/pengiriman/create"), petugas, """
                {"jadwalId":"JDL9041","jumlahPorsiDikirim":100}
                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("sekolahId wajib diisi"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            /api/jadwal/create | PETUGAS_SPPG | POST | Seluruh field wajib diisi
            /api/pengiriman/berangkat | PETUGAS_SPPG | PUT | Seluruh field wajib diisi
            /api/konfirmasi | OPERATOR_SEKOLAH | PUT | ID, kode, dan waktu diterima wajib diisi
            /api/sekolah/update | ADMIN | PUT | id wajib diisi
            """)
    void endpointMenolakPayloadKosongDenganPesanYangBisaDitindaklanjuti(String url, String role, String method,
            String pesan) throws Exception {
        mvc.perform(json(request(HttpMethod.valueOf(method), URI.create(url)), token(role, "DPR0001"), "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString(pesan)));
    }

    @Test
    void ubahAlokasiTidakBisaMengirimDiBawahSnapshotKebutuhan() throws Exception {
        var alokasi = buatPengiriman("PGR9041", buatJadwal("JDL9041", "DPR0001", "DRAF"), "DIJADWALKAN");
        mvc.perform(json(put("/api/pengiriman/update"), token("PETUGAS_SPPG", "DPR0001"), """
                {"id":"PGR9041","jumlahPorsiDikirim":99}
                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Jumlah porsi dikirim kurang dari snapshot kebutuhan"));
        assertEquals(100, alokasi.getJumlahPorsiDikirim());
    }

    @Test
    void konfirmasiMemerlukanNamaPenerimaJikaProfilTidakMenyediakannya() throws Exception {
        var alokasi = buatPengiriman("PGR9041", buatJadwal("JDL9041", "DPR0001", "FINAL"), "DALAM_PERJALANAN");
        alokasi.getSekolah().setOperatorSekolahId("AKN0001");
        alokasi.setKodeKonfirmasi("UJI123");
        String operator = tokenUji("{\"alg\":\"HS256\"}", """
                {"sub":"AKN0001","role":"OPERATOR_SEKOLAH","exp":%d}
                """.formatted(Instant.now().plusSeconds(600).getEpochSecond()));
        mvc.perform(json(put("/api/konfirmasi"), operator, """
                {"id":"PGR9041","kodeKonfirmasi":"UJI123","waktuDiterima":"%s","jenisKonfirmasi":"TERIMA",
                 "jumlahPorsiDiterima":100,"kondisiPenerimaan":"BAIK"}
                """.formatted(WAKTU.plusHours(1)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Nama penerima wajib diisi"));
        assertEquals("DALAM_PERJALANAN", alokasi.getStatus());
    }

    @Test
    void perubahanDapurMemerlukanIdMeskiFormTambahMengizinkanIdKosong() throws Exception {
        mvc.perform(json(put("/api/dapur/update"), token("ADMIN", ""), """
                {"namaDapur":"Dapur Uji","alamat":"Jl. Uji","wilayah":"Bogor","kapasitasProduksiHarian":200,
                 "namaPenanggungJawab":"Petugas","telepon":"021123"}
                """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("ID dapur wajib diisi"));
    }

    @Test
    void sinkronSekolahMemerlukanJenjang() throws Exception {
        mvc.perform(post("/api/internal/sync/sekolah").header("X-API-KEY", "mbg3-internal-test-key")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":"SKL9041","npsn":"43219041","namaSekolah":"SD Uji","statusMitra":"AKTIF"}
                        """)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Jenjang sekolah harus SD, SMP, atau SMA_SMK"));
    }

    private JadwalDistribusi buatJadwal(String id, String dapurId, String status) {
        return jadwal.save(new JadwalDistribusi(id, dapur.findById(dapurId).orElseThrow(),
                WAKTU.toLocalDate(), 500, 0, status, null, WAKTU, WAKTU));
    }

    private Pengiriman buatPengiriman(String id, JadwalDistribusi j, String status) {
        String nomor = id.substring(3);
        var tujuan = sekolah.save(new Sekolah("SKL" + nomor, j.getDapur(), "4321" + nomor, "Sekolah " + nomor,
                "SD", "Bogor", 100, "Petugas", "123", "AKTIF", WAKTU, WAKTU));
        return pengiriman.save(new Pengiriman(id, j, tujuan, null, 100, 100, status, null,
                WAKTU, WAKTU.plusHours(4), 0, null, null, null, WAKTU, WAKTU, null, null));
    }

    private void buatRiwayat(String id, Pengiriman p, OffsetDateTime waktu) {
        riwayat.save(new RiwayatStatusPengiriman(id, p, "DALAM_PERJALANAN", "GAGAL", waktu,
                "Kendaraan mogok", waktu, "AKN0001", "PETUGAS_SPPG", RiwayatStatusPengiriman.Sumber.MANUAL));
    }

    static String token(String role, String dapurId) throws Exception {
        long iat = Instant.now().getEpochSecond();
        long exp = iat + 600;
        String klaimDapur = dapurId.isBlank() ? "" : ",\"dapurId\":\"" + dapurId + "\"";
        String claims = """
                {"sub":"AKN0001","username":"operator-uji","nama":"Operator Uji","role":"%s","iat":%d,"exp":%d%s}
                """.formatted(role, iat, exp, klaimDapur);
        return tokenUji("{\"alg\":\"HS256\",\"typ\":\"JWT\"}", claims);
    }

    static String tokenUji(String header, String claims) throws Exception {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String signed = encoder.encodeToString(header.getBytes(StandardCharsets.UTF_8))
                + "." + encoder.encodeToString(claims.getBytes(StandardCharsets.UTF_8));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "Bearer " + signed + "." + encoder.encodeToString(mac.doFinal(signed.getBytes(StandardCharsets.US_ASCII)));
    }
}
