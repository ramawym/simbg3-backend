package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.*;

public record TandaiGagalRequestDTO(String id, String alasan) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("alasan", alasan);
        return m;
    }
}
