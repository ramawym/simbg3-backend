package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(uniqueConstraints = @UniqueConstraint(columnNames = { "dapur_id", "tanggal_distribusi" }))
public class JadwalDistribusi {
    @Id
    private String id;
    @ManyToOne
    @JoinColumn(name = "dapur_id", nullable = false)
    private Dapur dapur;
    private LocalDate tanggalDistribusi;
    private Integer totalPorsiTersedia;
    @Builder.Default
    private Integer totalPorsiDialokasikan = 0;
    private String status;
    @Column(length = 1000)
    private String alasanPembatalan;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
