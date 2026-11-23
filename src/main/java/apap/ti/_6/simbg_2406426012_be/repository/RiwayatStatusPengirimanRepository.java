package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.*;

public interface RiwayatStatusPengirimanRepository extends JpaRepository<RiwayatStatusPengiriman, String>,
        JpaSpecificationExecutor<RiwayatStatusPengiriman> {
    List<RiwayatStatusPengiriman> findByPengirimanIdOrderByTanggalPerubahanAsc(String id);
}
