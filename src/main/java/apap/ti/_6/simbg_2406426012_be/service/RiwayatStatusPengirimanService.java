package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import java.time.OffsetDateTime;

public interface RiwayatStatusPengirimanService {
    void recordInitial(Pengiriman pengiriman, OffsetDateTime waktu);

    void recordTransition(Pengiriman pengiriman, String nextStatus, String keterangan, OffsetDateTime waktu);

    void recordSystemTransition(Pengiriman pengiriman, String nextStatus, String keterangan, OffsetDateTime waktu);
}
