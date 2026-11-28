package apap.ti._6.simbg_2406426012_be.dto.response;

import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman.Sumber;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;

public record AuditRiwayatResponseDTO(List<Item> items, int page, int size, long totalElements, int totalPages) {
    public record Item(String id, String pengirimanId, String sekolahId, String namaSekolah, String dapurId,
            String namaDapur, String statusSebelumnya, String statusBaru, OffsetDateTime tanggalPerubahan,
            String dilakukanOleh, String peranPengubah, String namaPelaku, Sumber sumber, String keterangan) {
        @JsonProperty("diubahOleh")
        public String diubahOleh() {
            return dilakukanOleh;
        }
    }
}
