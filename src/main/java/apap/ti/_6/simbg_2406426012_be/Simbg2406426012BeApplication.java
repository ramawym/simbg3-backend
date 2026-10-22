package apap.ti._6.simbg_2406426012_be;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import java.time.OffsetDateTime;
import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.*;

@SpringBootApplication
public class Simbg2406426012BeApplication {

	public static void main(String[] args) {
		SpringApplication.run(Simbg2406426012BeApplication.class, args);
	}

	@Bean
	CommandLineRunner seed(DapurRepository d, KurirRepository k) {
		return args -> {
			OffsetDateTime n = OffsetDateTime.now();
			if (d.count() == 0) {
				d.save(new Dapur("DPR0001", "Dapur MBG Bogor", "Jl. Pajajaran 1", "Bogor", 1000, "Siti Aminah", "0217000001", n, n));
				d.save(new Dapur("DPR0002", "Dapur MBG Bandung", "Jl. Asia Afrika 2", "Bandung", 1100, "Budi Santoso", "0227000002", n, n));
				d.save(new Dapur("DPR0003", "Dapur MBG Depok", "Jl. Margonda 3", "Depok", 1200, "Dewi Lestari", "0217000003", n, n));
				d.save(new Dapur("DPR0004", "Dapur MBG Bekasi", "Jl. Ahmad Yani 4", "Bekasi", 1300, "Agus Wijaya", "0217000004", n, n));
				d.save(new Dapur("DPR0005", "Dapur MBG Jakarta", "Jl. Sudirman 5", "Jakarta", 1400, "Rina Putri", "0217000005", n, n));
			}
			if (k.count() == 0) {
				k.save(new Kurir("KR0001", "Andi Saputra", "0812000001", "Pickup", "B 1001 ABC", n, n));
				k.save(new Kurir("KR0002", "Rudi Hartono", "0812000002", "Grandmax", "B 1002 ABC", n, n));
				k.save(new Kurir("KR0003", "Dimas Pratama", "0812000003", "Pickup", "B 1003 ABC", n, n));
				k.save(new Kurir("KR0004", "Fajar Nugraha", "0812000004", "Grandmax", "B 1004 ABC", n, n));
				k.save(new Kurir("KR0005", "Yoga Firmansyah", "0812000005", "Pickup", "B 1005 ABC", n, n));
			}
		};
	}

}
