package apap.ti._6.simbg_2406426012_be.dto.response;

import apap.ti._6.simbg_2406426012_be.model.RiwayatStatusPengiriman.Sumber;
import java.time.OffsetDateTime;
import java.util.List;

public record AuditRiwayatResponseDTO(List<Item> items, int page, int size, long totalElements, int totalPages) {
    public record Item(String id, String pengirimanId, String sekolahId, String namaSekolah, String dapurId,
            String namaDapur, String statusSebelumnya, String statusBaru, OffsetDateTime tanggalPerubahan,
            String diubahOleh, String peranPengubah, Sumber sumber, String keterangan) {}
}
