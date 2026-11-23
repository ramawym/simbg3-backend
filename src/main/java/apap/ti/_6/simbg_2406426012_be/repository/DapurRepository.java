package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.Dapur;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface DapurRepository extends JpaRepository<Dapur, String> {
    List<Dapur> findByUpdatedAtAfterOrderByIdAsc(OffsetDateTime updatedSince);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Dapur d where d.id = :id")
    Optional<Dapur> findForUpdate(@Param("id") String id);
}
