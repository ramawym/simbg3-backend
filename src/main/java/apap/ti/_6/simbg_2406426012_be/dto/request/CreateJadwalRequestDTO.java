package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.LinkedHashMap;
import java.util.Map;

public record CreateJadwalRequestDTO(String dapurId, String tanggalDistribusi, Integer totalPorsiTersedia) {
    public CreateJadwalRequestDTO {
        if (dapurId == null || tanggalDistribusi == null || totalPorsiTersedia == null)
            throw new IllegalArgumentException("Seluruh field wajib diisi");
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dapurId", dapurId);
        m.put("tanggalDistribusi", tanggalDistribusi);
        m.put("totalPorsiTersedia", totalPorsiTersedia);
        return m;
    }
}
