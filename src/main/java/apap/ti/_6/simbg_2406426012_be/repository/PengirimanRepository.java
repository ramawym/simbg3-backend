package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PengirimanRepository extends JpaRepository<Pengiriman, String> {
    List<Pengiriman> findBySekolahId(String id);

    List<Pengiriman> findByJadwalId(String id);

    List<Pengiriman> findByJadwalIdAndStatusNot(String id, String status);

    List<Pengiriman> findByStatusOrderByBatasWaktuTibaAsc(String status);

    boolean existsByJadwalIdAndSekolahIdAndStatusNot(String jadwal, String sekolah, String status);

    boolean existsBySekolahIdAndStatusIn(String id, Collection<String> statuses);

    long countByStatus(String status);
}
