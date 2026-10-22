package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.LinkedHashMap;
import java.util.Map;

public record CreateSekolahRequestDTO(String dapurId, String npsn, String namaSekolah, String jenjang, String alamat,
        Integer kebutuhanPorsiHarian, String namaKontak, String teleponKontak) {
    public CreateSekolahRequestDTO {
        if (dapurId == null || npsn == null || namaSekolah == null || jenjang == null || alamat == null
                || kebutuhanPorsiHarian == null || namaKontak == null || teleponKontak == null)
            throw new IllegalArgumentException("Seluruh field wajib diisi");
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dapurId", dapurId);
        m.put("npsn", npsn);
        m.put("namaSekolah", namaSekolah);
        m.put("jenjang", jenjang);
        m.put("alamat", alamat);
        m.put("kebutuhanPorsiHarian", kebutuhanPorsiHarian);
        m.put("namaKontak", namaKontak);
        m.put("teleponKontak", teleponKontak);
        return m;
    }
}
