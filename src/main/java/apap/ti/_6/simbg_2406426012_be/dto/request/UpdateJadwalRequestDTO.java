package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.*;

public record UpdateJadwalRequestDTO(String id, Integer totalPorsiTersedia) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("totalPorsiTersedia", totalPorsiTersedia);
        return m;
    }
}
