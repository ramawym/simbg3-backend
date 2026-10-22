package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.*;

public record CekKonfirmasiRequestDTO(String id, String kodeKonfirmasi) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("kodeKonfirmasi", kodeKonfirmasi);
        return m;
    }
}
