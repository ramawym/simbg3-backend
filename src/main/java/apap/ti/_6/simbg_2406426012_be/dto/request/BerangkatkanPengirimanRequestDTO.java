package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.LinkedHashMap;
import java.util.Map;

public record BerangkatkanPengirimanRequestDTO(String id, String kurirId, String waktuBerangkat) {
    public BerangkatkanPengirimanRequestDTO {
        if (id == null || kurirId == null || waktuBerangkat == null)
            throw new IllegalArgumentException("Seluruh field wajib diisi");
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("kurirId", kurirId);
        m.put("waktuBerangkat", waktuBerangkat);
        return m;
    }
}
