package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import java.time.OffsetDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Dapur {
    @Id
    private String id;
    private String namaDapur;
    private String alamat;
    private String wilayah;
    private Integer kapasitasProduksiHarian;
    private String namaPenanggungJawab;
    private String telepon;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    @Column(nullable = false)
    @ColumnDefault("'AKTIF'")
    private String status = "AKTIF";
}
