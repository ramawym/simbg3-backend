package apap.ti._6.simbg_2406426012_be.dto.request;

import java.util.LinkedHashMap;
import java.util.Map;

public record KonfirmasiPenerimaanRequestDTO(String id, String kodeKonfirmasi, String waktuDiterima,
        String jenisKonfirmasi, Integer jumlahPorsiDiterima, String kondisiPenerimaan, String namaPenerimaSekolah,
        String catatanPenerimaan) {
    public KonfirmasiPenerimaanRequestDTO {
        if (id == null || kodeKonfirmasi == null || waktuDiterima == null || namaPenerimaSekolah == null)
            throw new IllegalArgumentException("ID, kode, waktu diterima, dan nama penerima wajib diisi");
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("kodeKonfirmasi", kodeKonfirmasi);
        m.put("waktuDiterima", waktuDiterima);
        m.put("jenisKonfirmasi", jenisKonfirmasi);
        m.put("jumlahPorsiDiterima", jumlahPorsiDiterima);
        m.put("kondisiPenerimaan", kondisiPenerimaan);
        m.put("namaPenerimaSekolah", namaPenerimaSekolah);
        m.put("catatanPenerimaan", catatanPenerimaan);
        return m;
    }
}
