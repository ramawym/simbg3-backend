package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiwayatStatusPengiriman {
    @Id
    private String id;
    @ManyToOne
    @JoinColumn(name = "pengiriman_id", nullable = false)
    private Pengiriman pengiriman;
    private String statusSebelumnya;
    private String statusBaru;
    private OffsetDateTime tanggalPerubahan;
    @Column(length = 2000)
    private String keterangan;
    private OffsetDateTime createdAt;
    private String diubahOleh;
    private String peranPengubah;
    @Enumerated(EnumType.STRING)
    private Sumber sumber;

    public enum Sumber { MANUAL, SISTEM }
}
