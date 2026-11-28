package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@Data
@NoArgsConstructor
public class RiwayatStatusPengiriman {
    private String namaPelaku;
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

    public RiwayatStatusPengiriman(String id, Pengiriman pengiriman, String statusSebelumnya, String statusBaru, OffsetDateTime tanggalPerubahan, String keterangan, OffsetDateTime createdAt, String diubahOleh, String peranPengubah, Sumber sumber) {
        this.id = id;
        this.pengiriman = pengiriman;
        this.statusSebelumnya = statusSebelumnya;
        this.statusBaru = statusBaru;
        this.tanggalPerubahan = tanggalPerubahan;
        this.keterangan = keterangan;
        this.createdAt = createdAt;
        this.diubahOleh = diubahOleh;
        this.peranPengubah = peranPengubah;
        this.sumber = sumber;
    }

}
