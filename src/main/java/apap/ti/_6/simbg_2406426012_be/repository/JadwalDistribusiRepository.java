package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.JadwalDistribusi;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.*;
import java.util.*;

public interface JadwalDistribusiRepository extends JpaRepository<JadwalDistribusi, String> {
    boolean existsByDapurIdAndTanggalDistribusi(String id, LocalDate tanggal);

    boolean existsByDapurIdAndTanggalDistribusiAndStatusNot(String id, LocalDate tanggal, String status);

    List<JadwalDistribusi> findByTanggalDistribusi(LocalDate tanggal);

    List<JadwalDistribusi> findByStatus(String status);
}
