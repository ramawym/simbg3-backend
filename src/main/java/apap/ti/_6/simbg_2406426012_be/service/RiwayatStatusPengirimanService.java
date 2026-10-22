package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import java.time.OffsetDateTime;

public interface RiwayatStatusPengirimanService {
    void recordTransition(Pengiriman pengiriman, String nextStatus, String keterangan, OffsetDateTime waktu);
}
