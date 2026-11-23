package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.time.LocalDate;
import java.util.*;

public interface PengirimanRepository extends JpaRepository<Pengiriman, String>, JpaSpecificationExecutor<Pengiriman> {
    List<Pengiriman> findBySekolahId(String id);

    List<Pengiriman> findByJadwalId(String id);

    List<Pengiriman> findByJadwalIdAndStatusNot(String id, String status);

    List<Pengiriman> findByStatusOrderByBatasWaktuTibaAsc(String status);

    List<Pengiriman> findByJadwal_TanggalDistribusiBetweenAndStatusIn(
            LocalDate dari, LocalDate sampai, Collection<String> statuses);

    boolean existsByJadwalIdAndSekolahIdAndStatusNot(String jadwal, String sekolah, String status);

    boolean existsBySekolahIdAndStatusIn(String id, Collection<String> statuses);

    long countByStatus(String status);
}
