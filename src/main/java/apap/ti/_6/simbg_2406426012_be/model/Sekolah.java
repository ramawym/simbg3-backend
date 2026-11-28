package apap.ti._6.simbg_2406426012_be.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@org.hibernate.annotations.DynamicUpdate
@Data
@NoArgsConstructor
public class Sekolah {
    @Id
    private String id;
    @ManyToOne
    @JoinColumn(name = "dapur_id")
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
    private String operatorSekolahId;
    private OffsetDateTime updatedAtMbg2;
    private OffsetDateTime terakhirSinkronAt;

    public Sekolah(String id, Dapur dapur, String npsn, String namaSekolah, String jenjang, String alamat, Integer kebutuhanPorsiHarian, String namaKontak, String teleponKontak, String status, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.dapur = dapur;
        this.npsn = npsn;
        this.namaSekolah = namaSekolah;
        this.jenjang = jenjang;
        this.alamat = alamat;
        this.kebutuhanPorsiHarian = kebutuhanPorsiHarian;
        this.namaKontak = namaKontak;
        this.teleponKontak = teleponKontak;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

}
