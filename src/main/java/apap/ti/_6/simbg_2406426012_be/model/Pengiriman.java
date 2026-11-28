package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Pengiriman {
    @Id
    private String id;
    @ManyToOne
    @JoinColumn(name = "jadwal_id", nullable = false)
    private JadwalDistribusi jadwal;
    @ManyToOne
    @JoinColumn(name = "sekolah_id", nullable = false)
    private Sekolah sekolah;
    @ManyToOne
    @JoinColumn(name = "kurir_id")
    private Kurir kurir;
    private Integer kebutuhanPorsi;
    private Integer jumlahPorsiDikirim;
    private String status;
    private String kodeKonfirmasi;
    private OffsetDateTime waktuBerangkat;
    private OffsetDateTime batasWaktuTiba;
    private Integer jumlahPorsiDiterima;
    private String kondisiPenerimaan;
    private String namaPenerimaSekolah;
    @Column(length = 2000)
    private String catatanPenerimaan;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime waktuDiterima;
    private String menuSiklusId;
}
