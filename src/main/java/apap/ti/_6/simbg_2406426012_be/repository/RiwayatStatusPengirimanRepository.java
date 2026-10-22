package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface RiwayatStatusPengirimanRepository extends JpaRepository<RiwayatStatusPengiriman, String> {
    List<RiwayatStatusPengiriman> findByPengirimanIdOrderByTanggalPerubahanAsc(String id);
}
