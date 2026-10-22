package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Sekolah {
    @Id
    private String id;
    @ManyToOne
    @JoinColumn(name = "dapur_id", nullable = false)
    private Dapur dapur;
    @Column(unique = true, nullable = false, length = 8)
    private String npsn;
    private String namaSekolah;
    private String jenjang;
    @Column(length = 1000)
    private String alamat;
    private Integer kebutuhanPorsiHarian;
    private String namaKontak;
    private String teleponKontak;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
