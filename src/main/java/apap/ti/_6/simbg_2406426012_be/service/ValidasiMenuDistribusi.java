package apap.ti._6.simbg_2406426012_be.service;

import apap.ti._6.simbg_2406426012_be.model.JadwalDistribusi;
import apap.ti._6.simbg_2406426012_be.model.JenjangSekolah;
import apap.ti._6.simbg_2406426012_be.model.Pengiriman;
import apap.ti._6.simbg_2406426012_be.model.Sekolah;
import apap.ti._6.simbg_2406426012_be.repository.SekolahRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ValidasiMenuDistribusi {
    private final MenuClient client;
    private final SekolahRepository sekolah;

    public ValidasiMenuDistribusi(MenuClient client, SekolahRepository sekolah) {
        this.client = client;
        this.sekolah = sekolah;
    }

    public void wajibAdaUntukDapur(String dapurId, LocalDate tanggal) {
        boolean ada = client.untukDapur(dapurId, tanggal)
                .map(daftar -> daftar.stream().anyMatch(menu -> sesuaiJadwal(menu, dapurId, tanggal)))
                .orElseGet(() -> sekolah.findByDapurIdAndStatus(dapurId, "AKTIF").stream()
                        .anyMatch(s -> cari(dapurId, tanggal, s).isPresent()));
        if (!ada) {
            throw new IllegalStateException("Tidak ada Menu Siklus DISETUJUI untuk dapur " + dapurId
                    + " pada " + tanggal);
        }
    }

    public Optional<String> cari(String dapurId, LocalDate tanggal, Sekolah tujuan) {
        return daftar(dapurId, tanggal, tujuan).stream().min(String::compareTo);
    }

    public String wajib(JadwalDistribusi jadwal, Sekolah tujuan) {
        return cari(jadwal.getDapur().getId(), jadwal.getTanggalDistribusi(), tujuan)
                .orElseThrow(() -> new IllegalStateException("Tidak ada Menu Siklus DISETUJUI yang sesuai untuk "
                        + tujuan.getNamaSekolah() + " (" + tujuan.getId() + ")"));
    }

    public void validasiFinalisasi(JadwalDistribusi jadwal, List<Pengiriman> alokasi) {
        var tidakValid = new ArrayList<String>();
        var tautkan = new LinkedHashMap<Pengiriman, String>();
        for (Pengiriman p : alokasi) {
            Sekolah tujuan = p.getSekolah();
            List<String> daftar = daftar(jadwal.getDapur().getId(), jadwal.getTanggalDistribusi(), tujuan);
            String menu = p.getMenuSiklusId();
            if (menu == null && !daftar.isEmpty()) {
                tautkan.put(p, daftar.stream().min(String::compareTo).orElseThrow());
            } else if (menu == null || !daftar.contains(menu)) {
                tidakValid.add(tujuan.getNamaSekolah() + " (" + tujuan.getId() + ")");
            }
        }
        if (!tidakValid.isEmpty()) {
            throw new IllegalStateException("Menu Siklus tidak lagi DISETUJUI atau tidak tersedia: "
                    + String.join(", ", tidakValid));
        }
        tautkan.forEach(Pengiriman::setMenuSiklusId);
    }

    private List<String> daftar(String dapurId, LocalDate tanggal, Sekolah tujuan) {
        JenjangSekolah jenjang = JenjangSekolah.wajib(tujuan.getJenjang());
        return client.untukSekolah(dapurId, tujuan.getId(), tanggal).stream()
                .filter(menu -> sesuaiJadwal(menu, dapurId, tanggal))
                .filter(menu -> menu.sekolahId() == null || tujuan.getId().equals(menu.sekolahId()))
                .filter(menu -> menu.jenjang() == null || jenjang == JenjangSekolah.dari(menu.jenjang()))
                .map(MenuClient.Menu::id)
                .toList();
    }

    private boolean sesuaiJadwal(MenuClient.Menu menu, String dapurId, LocalDate tanggal) {
        return menu.id() != null && !menu.id().isBlank() && "DISETUJUI".equalsIgnoreCase(menu.status())
                && (menu.dapurId() == null || dapurId.equals(menu.dapurId()))
                && (menu.tanggal() == null || tanggal.equals(menu.tanggal()));
    }
}
