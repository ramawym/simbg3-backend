package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.JadwalDistribusi;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.time.*;
import java.util.*;

public interface JadwalDistribusiRepository extends JpaRepository<JadwalDistribusi, String>, JpaSpecificationExecutor<JadwalDistribusi> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from JadwalDistribusi j where j.id = :id")
    Optional<JadwalDistribusi> findForUpdate(@Param("id") String id);

    boolean existsByDapurIdAndTanggalDistribusi(String id, LocalDate tanggal);

    boolean existsByDapurIdAndTanggalDistribusiAndStatusNot(String id, LocalDate tanggal, String status);

    List<JadwalDistribusi> findByTanggalDistribusi(LocalDate tanggal);

    List<JadwalDistribusi> findByStatus(String status);

    List<JadwalDistribusi> findByDapurIdAndStatusIn(String dapurId, Collection<String> statuses);
}
