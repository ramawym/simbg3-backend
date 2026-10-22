package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Kurir {
    @Id
    private String id;
    private String nama;
    private String telepon;
    private String jenisKendaraan;
    @Column(unique = true)
    private String platNomor;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
