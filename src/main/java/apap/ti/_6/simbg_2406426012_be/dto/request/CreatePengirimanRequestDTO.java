package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.*;

public record CreatePengirimanRequestDTO(String jadwalId, String sekolahId, Integer jumlahPorsiDikirim) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("jadwalId", jadwalId);
        m.put("sekolahId", sekolahId);
        m.put("jumlahPorsiDikirim", jumlahPorsiDikirim);
        return m;
    }
}
