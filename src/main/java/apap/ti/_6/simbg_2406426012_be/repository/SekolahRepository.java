package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.Sekolah;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface SekolahRepository extends JpaRepository<Sekolah, String> {
    boolean existsByNpsn(String npsn);

    List<Sekolah> findByDapurId(String id);

    List<Sekolah> findByStatus(String status);

    List<Sekolah> findByDapurIdAndStatus(String id, String status);
}
