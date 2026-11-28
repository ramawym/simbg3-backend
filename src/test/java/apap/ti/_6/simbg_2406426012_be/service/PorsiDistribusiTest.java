package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PorsiDistribusiTest {
    @Test
    void jumlahkanPorsiUntukBerbagaiStatusAkhir() {
        var totals = PorsiDistribusi.total(List.of(
                pengiriman("DITERIMA", 50, 50),
                pengiriman("DITERIMA_SEBAGIAN", 50, 30),
                pengiriman("DITOLAK", 50, 20),
                pengiriman("KEDALUWARSA", 50, null),
                pengiriman("GAGAL", 50, 5)));
        assertEquals(250, totals.porsiDikirim());
        assertEquals(80, totals.porsiDiterima());
        assertEquals(170, totals.porsiTerbuang());
    }

    @Test
    void totalTanpaPengirimanBernilaiNol() {
        assertEquals(new PorsiDistribusi.Totals(0, 0, 0), PorsiDistribusi.total(List.of()));
    }

    @Test
    void pengirimanLamaTanpaAngkaPenerimaanMengikutiStatus() {
        assertEquals(50, PorsiDistribusi.diterima(pengiriman("DITERIMA", 50, null)));
        assertEquals(0, PorsiDistribusi.diterima(pengiriman("DITERIMA_SEBAGIAN", 50, null)));
    }

    private Pengiriman pengiriman(String status, int dikirim, Integer diterima) {
        Pengiriman p = new Pengiriman();
        p.setStatus(status);
        p.setJumlahPorsiDikirim(dikirim);
        p.setJumlahPorsiDiterima(diterima);
        return p;
    }
}
