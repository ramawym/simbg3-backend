package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.dto.response.PemetaanSekolahResponseDTO;
import apap.ti._6.simbg_2406426012_be.model.Sekolah;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.*;

public interface SekolahRepository extends JpaRepository<Sekolah, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sekolah s where s.id = :id")
    Optional<Sekolah> findForUpdate(String id);

    List<Sekolah> findByDapurId(String id);

    List<Sekolah> findByDapurIdAndStatus(String id, String status);

    @Query("""
            select new apap.ti._6.simbg_2406426012_be.dto.response.PemetaanSekolahResponseDTO(
                s.id, s.namaSekolah, d.id, d.namaDapur, s.status)
            from Sekolah s join s.dapur d
            where (:dapurId is null or d.id = :dapurId)
                and (:sekolahId is null or s.id = :sekolahId)
            order by s.id
            """)
    List<PemetaanSekolahResponseDTO> pemetaan(String dapurId, String sekolahId);
}
