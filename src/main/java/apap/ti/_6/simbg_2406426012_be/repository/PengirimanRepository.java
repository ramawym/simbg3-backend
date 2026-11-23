package apap.ti._6.simbg_2406426012_be.repository;

import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.time.LocalDate;
import java.util.*;

public interface PengirimanRepository extends JpaRepository<Pengiriman, String>, JpaSpecificationExecutor<Pengiriman> {
    @org.springframework.data.jpa.repository.Query("select p.jadwal.id from Pengiriman p where p.id = :id")
    Optional<String> findJadwalIdByPengirimanId(@org.springframework.data.repository.query.Param("id") String id);

    List<Pengiriman> findBySekolahId(String id);

    List<Pengiriman> findByJadwalId(String id);

    List<Pengiriman> findByJadwalIdAndStatusNot(String id, String status);

    List<Pengiriman> findByStatusOrderByBatasWaktuTibaAsc(String status);

    List<Pengiriman> findByJadwal_TanggalDistribusiBetweenAndStatusIn(
            LocalDate dari, LocalDate sampai, Collection<String> statuses);

    boolean existsByJadwalIdAndSekolahIdAndStatusNot(String jadwal, String sekolah, String status);

    boolean existsBySekolahIdAndStatusIn(String id, Collection<String> statuses);

    boolean existsByJadwal_Dapur_IdAndStatusIn(String dapurId, Collection<String> statuses);

    @org.springframework.data.jpa.repository.Query("""
            select p.jadwal.id as jadwalId, count(distinct p.sekolah.id) as jumlah
            from Pengiriman p where p.jadwal.id in :ids and p.status <> 'DIBATALKAN'
            group by p.jadwal.id
            """)
    List<JumlahSekolah> hitungSekolahTeralokasi(@org.springframework.data.repository.query.Param("ids") Collection<String> ids);

    interface JumlahSekolah {
        String getJadwalId();
        long getJumlah();
    }

    long countByStatus(String status);
}
