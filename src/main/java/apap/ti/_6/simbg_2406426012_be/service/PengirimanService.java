package apap.ti._6.simbg_2406426012_be.service;

import java.util.*;
import apap.ti._6.simbg_2406426012_be.dto.response.*;

public interface PengirimanService {
    PengirimanResponseDTO create(Map<String, Object> r);

    PengirimanResponseDTO update(Map<String, Object> r);

    PengirimanResponseDTO cancel(String id);

    PengirimanResponseDTO get(String id);

    List<PengirimanResponseDTO> list(String status, String dapurId, String q);

    PengirimanResponseDTO depart(Map<String, Object> r);

    PengirimanResponseDTO fail(Map<String, Object> r);

    KonfirmasiRingkasResponseDTO checkConfirmation(Map<String, Object> r);

    PengirimanResponseDTO confirm(Map<String, Object> r);

    GenerateAlokasiResponseDTO generate(String jadwalId);

    AntrianKonfirmasiResponseDTO queue();

    BerandaResponseDTO dashboard();

    StatistikResponseDTO statistics(String period, int year);
}
