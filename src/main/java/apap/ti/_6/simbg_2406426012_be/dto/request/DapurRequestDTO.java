package apap.ti._6.simbg_2406426012_be.dto.request;

public record DapurRequestDTO(String id, String namaDapur, String alamat, String wilayah,
        Integer kapasitasProduksiHarian, String namaPenanggungJawab, String telepon) {
    public DapurRequestDTO {
        if (namaDapur == null || namaDapur.isBlank() || alamat == null || alamat.isBlank()
                || wilayah == null || wilayah.isBlank() || namaPenanggungJawab == null || namaPenanggungJawab.isBlank()
                || telepon == null || telepon.isBlank()) {
            throw new IllegalArgumentException("Nama dapur, alamat, wilayah, penanggung jawab, dan telepon wajib diisi");
        }
        if (kapasitasProduksiHarian == null || kapasitasProduksiHarian <= 100) {
            throw new IllegalArgumentException("Kapasitas produksi harian harus lebih dari 100");
        }
    }
}
