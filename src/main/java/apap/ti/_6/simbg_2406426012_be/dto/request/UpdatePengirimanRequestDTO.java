package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.*;

public record UpdatePengirimanRequestDTO(String id, Integer jumlahPorsiDikirim) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("jumlahPorsiDikirim", jumlahPorsiDikirim);
        return m;
    }
}
