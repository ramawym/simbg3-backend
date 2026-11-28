package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.*;

public record UpdateSekolahRequestDTO(String id, String dapurId, Integer kebutuhanPorsiHarian, String namaKontak, String teleponKontak) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        if (dapurId != null)
            m.put("dapurId", dapurId);
        if (kebutuhanPorsiHarian != null)
            m.put("kebutuhanPorsiHarian", kebutuhanPorsiHarian);
        if (namaKontak != null)
            m.put("namaKontak", namaKontak);
        if (teleponKontak != null)
            m.put("teleponKontak", teleponKontak);
        return m;
    }
}
