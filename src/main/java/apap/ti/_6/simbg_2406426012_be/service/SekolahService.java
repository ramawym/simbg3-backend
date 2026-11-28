package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.dto.response.SekolahResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.PemetaanSekolahResponseDTO;
import apap.ti._6.simbg_2406426012_be.dto.response.RekapPenerimaResponseDTO;
import java.util.*;

public interface SekolahService {

    SekolahResponseDTO update(Map<String, Object> request);

    SekolahResponseDTO get(String id);

    List<SekolahResponseDTO> list(String status, String jenjang, String dapurId, String query, Penugasan penugasan);

    List<PemetaanSekolahResponseDTO> pemetaan(String dapurId, String sekolahId);

    RekapPenerimaResponseDTO rekapPenerima(String sekolahId);

    PengirimanAktif pengirimanAktif(String sekolahId);

    enum Penugasan { SUDAH_DITUGASKAN, BELUM_DITUGASKAN }

    record PengirimanAktif(int jumlahAktif, boolean adaDijadwalkan, boolean adaDalamPerjalanan) {}
}
