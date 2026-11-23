package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import java.util.List;
import java.util.Set;

final class PorsiDistribusi {
    private static final Set<String> DITERIMA = Set.of("DITERIMA", "DITERIMA_SEBAGIAN");
    static final Set<String> STATUS_AKHIR = Set.of("DITERIMA", "DITERIMA_SEBAGIAN", "DITOLAK", "KEDALUWARSA", "GAGAL");

    private PorsiDistribusi() {
    }

    static int diterima(Pengiriman pengiriman) {
        if (!DITERIMA.contains(pengiriman.getStatus())) {
            return 0;
        }
        if (pengiriman.getJumlahPorsiDiterima() != null) {
            return pengiriman.getJumlahPorsiDiterima();
        }
        return "DITERIMA".equals(pengiriman.getStatus()) ? pengiriman.getJumlahPorsiDikirim() : 0;
    }

    static int terbuang(Pengiriman pengiriman) {
        return pengiriman.getJumlahPorsiDikirim() - diterima(pengiriman);
    }

    static Totals total(List<Pengiriman> pengiriman) {
        return new Totals(
                pengiriman.stream().mapToLong(Pengiriman::getJumlahPorsiDikirim).sum(),
                pengiriman.stream().mapToLong(PorsiDistribusi::diterima).sum(),
                pengiriman.stream().mapToLong(PorsiDistribusi::terbuang).sum());
    }

    record Totals(long porsiDikirim, long porsiDiterima, long porsiTerbuang) {
    }
}
