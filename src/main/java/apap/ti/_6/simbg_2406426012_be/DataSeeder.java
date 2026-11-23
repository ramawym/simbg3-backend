package apap.ti._6.simbg_2406426012_be;

import apap.ti._6.simbg_2406426012_be.config.WaktuDistribusi;
import apap.ti._6.simbg_2406426012_be.model.Dapur;
import apap.ti._6.simbg_2406426012_be.model.Kurir;
import apap.ti._6.simbg_2406426012_be.repository.DapurRepository;
import apap.ti._6.simbg_2406426012_be.repository.KurirRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataSeeder implements CommandLineRunner {
    private final DapurRepository d;
    private final KurirRepository k;

    public DataSeeder(DapurRepository d, KurirRepository k) {
        this.d = d;
        this.k = k;
    }

    @Override
    @Transactional
    public void run(String... args) {
        var n = WaktuDistribusi.now();
        if (d.count() == 0) {
            d.save(new Dapur("DPR0001", "Dapur MBG Bogor", "Jl. Pajajaran 1", "Bogor", 1000, "Siti Aminah", "0217000001", n, n, "AKTIF"));
            d.save(new Dapur("DPR0002", "Dapur MBG Bandung", "Jl. Asia Afrika 2", "Bandung", 1100, "Budi Santoso", "0227000002", n, n, "AKTIF"));
            d.save(new Dapur("DPR0003", "Dapur MBG Depok", "Jl. Margonda 3", "Depok", 1200, "Dewi Lestari", "0217000003", n, n, "AKTIF"));
            d.save(new Dapur("DPR0004", "Dapur MBG Bekasi", "Jl. Ahmad Yani 4", "Bekasi", 1300, "Agus Wijaya", "0217000004", n, n, "AKTIF"));
            d.save(new Dapur("DPR0005", "Dapur MBG Jakarta", "Jl. Sudirman 5", "Jakarta", 1400, "Rina Putri", "0217000005", n, n, "AKTIF"));
        }
        if (k.count() == 0) {
            k.save(new Kurir("KR0001", "Andi Saputra", "0812000001", "PICKUP", "B 1001 ABC", n, n));
            k.save(new Kurir("KR0002", "Rudi Hartono", "0812000002", "GRANDMAX", "B 1002 ABC", n, n));
            k.save(new Kurir("KR0003", "Dimas Pratama", "0812000003", "PICKUP", "B 1003 ABC", n, n));
            k.save(new Kurir("KR0004", "Fajar Nugraha", "0812000004", "GRANDMAX", "B 1004 ABC", n, n));
            k.save(new Kurir("KR0005", "Yoga Firmansyah", "0812000005", "PICKUP", "B 1005 ABC", n, n));
        }
    }
}
