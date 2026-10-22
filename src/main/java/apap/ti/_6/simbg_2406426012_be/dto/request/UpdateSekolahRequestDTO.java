package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.*;

public record UpdateSekolahRequestDTO(String id, String dapurId, String npsn, String namaSekolah, String jenjang,
        String alamat, Integer kebutuhanPorsiHarian, String namaKontak, String teleponKontak) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        if (dapurId != null)
            m.put("dapurId", dapurId);
        if (npsn != null)
            m.put("npsn", npsn);
        if (namaSekolah != null)
            m.put("namaSekolah", namaSekolah);
        if (jenjang != null)
            m.put("jenjang", jenjang);
        if (alamat != null)
            m.put("alamat", alamat);
        if (kebutuhanPorsiHarian != null)
            m.put("kebutuhanPorsiHarian", kebutuhanPorsiHarian);
        if (namaKontak != null)
            m.put("namaKontak", namaKontak);
        if (teleponKontak != null)
            m.put("teleponKontak", teleponKontak);
        return m;
    }
}
