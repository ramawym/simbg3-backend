package apap.ti._6.simbg_2406426012_be.service;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MenuClient {
    List<Menu> untukSekolah(String dapurId, String sekolahId, LocalDate tanggal);

    // Implementasi MBG1 yang mewajibkan sekolahId dapat menolak pencarian per dapur.
    Optional<List<Menu>> untukDapur(String dapurId, LocalDate tanggal);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Menu(@JsonAlias("menuSiklusId") String id, String status, String dapurId, String sekolahId, LocalDate tanggal,
            @JsonAlias("jenjangSekolah") String jenjang) {}
}
