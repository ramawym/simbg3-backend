package apap.ti._6.simbg_2406426012_be;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import apap.ti._6.simbg_2406426012_be.model.*;
import apap.ti._6.simbg_2406426012_be.repository.*;

@Component
public class DataSeeder implements CommandLineRunner {
    private final DapurRepository d;
    private final KurirRepository k;
    private final SekolahRepository s;
    private final JadwalDistribusiRepository j;
    private final PengirimanRepository p;
    private final RiwayatStatusPengirimanRepository r;

    public DataSeeder(DapurRepository d, KurirRepository k, SekolahRepository s,
            JadwalDistribusiRepository j, PengirimanRepository p, RiwayatStatusPengirimanRepository r) {
        this.d = d;
        this.k = k;
        this.s = s;
        this.j = j;
        this.p = p;
        this.r = r;
    }

    @Override
    public void run(String... args) {
		OffsetDateTime n = OffsetDateTime.now(ZoneOffset.ofHours(7));
		if (d.count() == 0) {
			d.save(new Dapur("DPR0001", "Dapur MBG Bogor", "Jl. Pajajaran 1", "Bogor", 1000, "Siti Aminah", "0217000001", n, n));
			d.save(new Dapur("DPR0002", "Dapur MBG Bandung", "Jl. Asia Afrika 2", "Bandung", 1100, "Budi Santoso", "0227000002", n, n));
			d.save(new Dapur("DPR0003", "Dapur MBG Depok", "Jl. Margonda 3", "Depok", 1200, "Dewi Lestari", "0217000003", n, n));
			d.save(new Dapur("DPR0004", "Dapur MBG Bekasi", "Jl. Ahmad Yani 4", "Bekasi", 1300, "Agus Wijaya", "0217000004", n, n));
			d.save(new Dapur("DPR0005", "Dapur MBG Jakarta", "Jl. Sudirman 5", "Jakarta", 1400, "Rina Putri", "0217000005", n, n));
		}
		if (k.count() == 0) {
			k.save(new Kurir("KR0001", "Andi Saputra", "0812000001", "PICKUP", "B 1001 ABC", n, n));
			k.save(new Kurir("KR0002", "Rudi Hartono", "0812000002", "GRANDMAX", "B 1002 ABC", n, n));
			k.save(new Kurir("KR0003", "Dimas Pratama", "0812000003", "PICKUP", "B 1003 ABC", n, n));
			k.save(new Kurir("KR0004", "Fajar Nugraha", "0812000004", "GRANDMAX", "B 1004 ABC", n, n));
			k.save(new Kurir("KR0005", "Yoga Firmansyah", "0812000005", "PICKUP", "B 1005 ABC", n, n));
		}

		if (s.count() == 0 && d.findById("DPR0005").isPresent()) {
			s.save(new Sekolah("SKL0001", d.findById("DPR0001").orElseThrow(), "20100123", "SDN Tegallega 1", "SD", "Jl. Pajajaran No. 12, Bogor", 300, "Siti Aminah", "0251771234", "AKTIF", n, n));
			s.save(new Sekolah("SKL0002", d.findById("DPR0002").orElseThrow(), "20200124", "SMP Merdeka Bandung", "SMP", "Jl. Asia Afrika No. 20, Bandung", 300, "Budi Santoso", "0227000123", "AKTIF", n, n));
			s.save(new Sekolah("SKL0003", d.findById("DPR0003").orElseThrow(), "30200125", "SMAN 1 Depok", "SMA_SMK", "Jl. Margonda No. 30, Depok", 300, "Dewi Lestari", "0217000125", "AKTIF", n, n));
			s.save(new Sekolah("SKL0004", d.findById("DPR0004").orElseThrow(), "10200126", "SDN Bekasi Jaya", "SD", "Jl. Ahmad Yani No. 4, Bekasi", 300, "Agus Wijaya", "0217000126", "AKTIF", n, n));
			s.save(new Sekolah("SKL0005", d.findById("DPR0005").orElseThrow(), "10100127", "SMKN 5 Jakarta", "SMA_SMK", "Jl. Sudirman No. 5, Jakarta", 300, "Rina Putri", "0217000127", "AKTIF", n, n));
			s.save(new Sekolah("SKL0006", d.findById("DPR0001").orElseThrow(), "20100128", "SDN Pajajaran 2", "SD", "Jl. Pajajaran No. 28, Bogor", 250, "Nia Puspita", "0251771228", "AKTIF", n, n));
			s.save(new Sekolah("SKL0007", d.findById("DPR0002").orElseThrow(), "20200129", "SMP Cendekia Bandung", "SMP", "Jl. Merdeka No. 29, Bandung", 280, "Raka Firmansyah", "0227000129", "AKTIF", n, n));
			s.save(new Sekolah("SKL0008", d.findById("DPR0003").orElseThrow(), "30200130", "SMAN 2 Depok", "SMA_SMK", "Jl. Juanda No. 30, Depok", 275, "Maya Safitri", "0217000130", "AKTIF", n, n));
			s.save(new Sekolah("SKL0009", d.findById("DPR0004").orElseThrow(), "10200131", "SMP Bekasi Utara", "SMP", "Jl. Perjuangan No. 31, Bekasi", 260, "Fikri Ramadhan", "0217000131", "AKTIF", n, n));
			s.save(new Sekolah("SKL0010", d.findById("DPR0005").orElseThrow(), "10100132", "SDN Menteng 3", "SD", "Jl. Menteng Raya No. 32, Jakarta", 240, "Laras Wulandari", "0217000132", "AKTIF", n, n));
		}

		LocalDate today = LocalDate.now(ZoneOffset.ofHours(7));
		OffsetDateTime departedToday = n.minusMinutes(30);
		if (!departedToday.toLocalDate().equals(today))
			departedToday = n;
		OffsetDateTime departedYesterday = atJakarta(today.minusDays(1), 8);
		OffsetDateTime departedTwoDaysAgo = atJakarta(today.minusDays(2), 8);
		OffsetDateTime departedThreeDaysAgo = atJakarta(today.minusDays(3), 8);
		if (j.count() == 0 && s.findById("SKL0005").isPresent()) {
			j.save(new JadwalDistribusi("JDL0001", d.findById("DPR0001").orElseThrow(), today.plusDays(2), 900, 310, "DRAF", null, n, n));
			j.save(new JadwalDistribusi("JDL0002", d.findById("DPR0002").orElseThrow(), today, 900, 310, "FINAL", null, departedToday.minusHours(2), departedToday));
			j.save(new JadwalDistribusi("JDL0003", d.findById("DPR0003").orElseThrow(), today.minusDays(1), 900, 310, "SELESAI", null, atJakarta(today.minusDays(1), 7), departedYesterday.plusHours(2)));
			j.save(new JadwalDistribusi("JDL0004", d.findById("DPR0004").orElseThrow(), today.minusDays(2), 900, 310, "SELESAI", null, atJakarta(today.minusDays(2), 7), departedTwoDaysAgo.plusHours(2)));
			j.save(new JadwalDistribusi("JDL0005", d.findById("DPR0005").orElseThrow(), today.minusDays(3), 900, 310, "SELESAI", null, atJakarta(today.minusDays(3), 7), departedThreeDaysAgo.plusHours(1)));
		}

		if (p.count() == 0 && j.findById("JDL0005").isPresent() && k.findById("KR0005").isPresent()) {
			p.save(new Pengiriman("PGR0001", j.findById("JDL0001").orElseThrow(), s.findById("SKL0001").orElseThrow(), null, 300, 310, "DIJADWALKAN", null, null, null, null, null, null, null, n, n, null));
			p.save(new Pengiriman("PGR0002", j.findById("JDL0002").orElseThrow(), s.findById("SKL0002").orElseThrow(), k.findById("KR0001").orElseThrow(), 300, 310, "DALAM_PERJALANAN", "K7Q2MX", departedToday, departedToday.plusMinutes(240), null, null, null, null, departedToday.minusMinutes(10), departedToday, null));
			p.save(new Pengiriman("PGR0003", j.findById("JDL0003").orElseThrow(), s.findById("SKL0003").orElseThrow(), k.findById("KR0002").orElseThrow(), 300, 310, "DITERIMA", "A1B2C3", departedYesterday, departedYesterday.plusMinutes(240), 310, "BAIK", "Dewi Penerima", null, departedYesterday.minusMinutes(10), departedYesterday.plusHours(2), departedYesterday.plusHours(2)));
			p.save(new Pengiriman("PGR0004", j.findById("JDL0004").orElseThrow(), s.findById("SKL0004").orElseThrow(), k.findById("KR0003").orElseThrow(), 300, 310, "DITERIMA_SEBAGIAN", "D4E5F6", departedTwoDaysAgo, departedTwoDaysAgo.plusMinutes(240), 290, "SEBAGIAN_RUSAK", "Agus Penerima", "20 porsi rusak saat perjalanan", departedTwoDaysAgo.minusMinutes(10), departedTwoDaysAgo.plusHours(2), departedTwoDaysAgo.plusHours(2)));
			p.save(new Pengiriman("PGR0005", j.findById("JDL0005").orElseThrow(), s.findById("SKL0005").orElseThrow(), k.findById("KR0004").orElseThrow(), 300, 310, "GAGAL", "G7H8J9", departedThreeDaysAgo, departedThreeDaysAgo.plusMinutes(240), 0, null, null, "Kendaraan mogok", departedThreeDaysAgo.minusMinutes(10), departedThreeDaysAgo.plusHours(1), null));
		}

		if (r.count() == 0 && p.findById("PGR0005").isPresent()) {
			Pengiriman first = p.findById("PGR0001").orElseThrow();
			Pengiriman second = p.findById("PGR0002").orElseThrow();
			Pengiriman third = p.findById("PGR0003").orElseThrow();
			Pengiriman fourth = p.findById("PGR0004").orElseThrow();
			Pengiriman fifth = p.findById("PGR0005").orElseThrow();
			r.save(new RiwayatStatusPengiriman("RSP0001", first, null, "DIJADWALKAN", first.getCreatedAt(), "Alokasi dibuat", first.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0002", second, null, "DIJADWALKAN", second.getCreatedAt(), "Alokasi dibuat", second.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0003", second, "DIJADWALKAN", "DALAM_PERJALANAN", departedToday, "Pengiriman diberangkatkan", departedToday));
			r.save(new RiwayatStatusPengiriman("RSP0004", third, null, "DIJADWALKAN", third.getCreatedAt(), "Alokasi dibuat", third.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0005", third, "DIJADWALKAN", "DALAM_PERJALANAN", departedYesterday, "Pengiriman diberangkatkan", departedYesterday));
			r.save(new RiwayatStatusPengiriman("RSP0006", third, "DALAM_PERJALANAN", "DITERIMA", third.getUpdatedAt(), "Porsi diterima lengkap", third.getUpdatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0007", fourth, null, "DIJADWALKAN", fourth.getCreatedAt(), "Alokasi dibuat", fourth.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0008", fourth, "DIJADWALKAN", "DALAM_PERJALANAN", departedTwoDaysAgo, "Pengiriman diberangkatkan", departedTwoDaysAgo));
			r.save(new RiwayatStatusPengiriman("RSP0009", fourth, "DALAM_PERJALANAN", "DITERIMA_SEBAGIAN", fourth.getUpdatedAt(), "Sebagian porsi rusak", fourth.getUpdatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0010", fifth, null, "DIJADWALKAN", fifth.getCreatedAt(), "Alokasi dibuat", fifth.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0011", fifth, "DIJADWALKAN", "DALAM_PERJALANAN", departedThreeDaysAgo, "Pengiriman diberangkatkan", departedThreeDaysAgo));
			r.save(new RiwayatStatusPengiriman("RSP0012", fifth, "DALAM_PERJALANAN", "GAGAL", fifth.getUpdatedAt(), "Kendaraan mogok", fifth.getUpdatedAt()));
		}

		if (p.findById("PGR0006").isEmpty() && j.findById("JDL0001").isPresent() && s.findById("SKL0006").isPresent()) {
			JadwalDistribusi plan = j.findById("JDL0001").orElseThrow();
			Pengiriman sample = new Pengiriman("PGR0006", plan, s.findById("SKL0006").orElseThrow(), null, 250, 260, "DIJADWALKAN", null, null, null, null, null, null, null, n, n, null);
			p.save(sample);
			plan.setTotalPorsiDialokasikan(plan.getTotalPorsiDialokasikan() + 260);
			j.save(plan);
			r.save(new RiwayatStatusPengiriman("RSP0101", sample, null, "DIJADWALKAN", n, "Alokasi dibuat", n));
		}
		if (p.findById("PGR0007").isEmpty() && j.findById("JDL0002").isPresent() && s.findById("SKL0007").isPresent()) {
			JadwalDistribusi plan = j.findById("JDL0002").orElseThrow();
			Pengiriman sample = new Pengiriman("PGR0007", plan, s.findById("SKL0007").orElseThrow(), k.findById("KR0002").orElseThrow(), 280, 290, "DALAM_PERJALANAN", "M8N2QX", departedToday, departedToday.plusMinutes(240), null, null, null, null, departedToday.minusMinutes(10), departedToday, null);
			p.save(sample);
			plan.setTotalPorsiDialokasikan(plan.getTotalPorsiDialokasikan() + 290);
			j.save(plan);
			r.save(new RiwayatStatusPengiriman("RSP0102", sample, null, "DIJADWALKAN", sample.getCreatedAt(), "Alokasi dibuat", sample.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0103", sample, "DIJADWALKAN", "DALAM_PERJALANAN", departedToday, "Pengiriman diberangkatkan", departedToday));
		}
		if (p.findById("PGR0008").isEmpty() && j.findById("JDL0003").isPresent() && s.findById("SKL0008").isPresent()) {
			JadwalDistribusi plan = j.findById("JDL0003").orElseThrow();
			Pengiriman sample = new Pengiriman("PGR0008", plan, s.findById("SKL0008").orElseThrow(), k.findById("KR0003").orElseThrow(), 275, 280, "DITOLAK", "N3P4R5", departedYesterday, departedYesterday.plusMinutes(240), 0, "RUSAK", "Maya Safitri", "Makanan rusak dan tidak dapat diterima", departedYesterday.minusMinutes(10), departedYesterday.plusHours(2), departedYesterday.plusHours(2));
			p.save(sample);
			plan.setTotalPorsiDialokasikan(plan.getTotalPorsiDialokasikan() + 280);
			j.save(plan);
			r.save(new RiwayatStatusPengiriman("RSP0104", sample, null, "DIJADWALKAN", sample.getCreatedAt(), "Alokasi dibuat", sample.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0105", sample, "DIJADWALKAN", "DALAM_PERJALANAN", departedYesterday, "Pengiriman diberangkatkan", departedYesterday));
			r.save(new RiwayatStatusPengiriman("RSP0106", sample, "DALAM_PERJALANAN", "DITOLAK", sample.getUpdatedAt(), "Makanan rusak dan tidak dapat diterima", sample.getUpdatedAt()));
		}
		if (p.findById("PGR0009").isEmpty() && j.findById("JDL0004").isPresent() && s.findById("SKL0009").isPresent()) {
			JadwalDistribusi plan = j.findById("JDL0004").orElseThrow();
			Pengiriman sample = new Pengiriman("PGR0009", plan, s.findById("SKL0009").orElseThrow(), k.findById("KR0004").orElseThrow(), 260, 270, "KEDALUWARSA", "T6V7W8", departedTwoDaysAgo, departedTwoDaysAgo.plusMinutes(240), 0, null, "Fikri Ramadhan", "Pengiriman melewati batas waktu aman konsumsi", departedTwoDaysAgo.minusMinutes(10), departedTwoDaysAgo.plusMinutes(250), departedTwoDaysAgo.plusMinutes(250));
			p.save(sample);
			plan.setTotalPorsiDialokasikan(plan.getTotalPorsiDialokasikan() + 270);
			j.save(plan);
			r.save(new RiwayatStatusPengiriman("RSP0107", sample, null, "DIJADWALKAN", sample.getCreatedAt(), "Alokasi dibuat", sample.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0108", sample, "DIJADWALKAN", "DALAM_PERJALANAN", departedTwoDaysAgo, "Pengiriman diberangkatkan", departedTwoDaysAgo));
			r.save(new RiwayatStatusPengiriman("RSP0109", sample, "DALAM_PERJALANAN", "KEDALUWARSA", sample.getUpdatedAt(), "Konfirmasi melewati batas waktu tiba", sample.getUpdatedAt()));
		}
		if (p.findById("PGR0010").isEmpty() && j.findById("JDL0005").isPresent() && s.findById("SKL0010").isPresent()) {
			JadwalDistribusi plan = j.findById("JDL0005").orElseThrow();
			Pengiriman sample = new Pengiriman("PGR0010", plan, s.findById("SKL0010").orElseThrow(), k.findById("KR0005").orElseThrow(), 240, 250, "DITERIMA", "X9Y2Z3", departedThreeDaysAgo, departedThreeDaysAgo.plusMinutes(240), 250, "BAIK", "Laras Wulandari", null, departedThreeDaysAgo.minusMinutes(10), departedThreeDaysAgo.plusHours(2), departedThreeDaysAgo.plusHours(2));
			p.save(sample);
			plan.setTotalPorsiDialokasikan(plan.getTotalPorsiDialokasikan() + 250);
			j.save(plan);
			r.save(new RiwayatStatusPengiriman("RSP0110", sample, null, "DIJADWALKAN", sample.getCreatedAt(), "Alokasi dibuat", sample.getCreatedAt()));
			r.save(new RiwayatStatusPengiriman("RSP0111", sample, "DIJADWALKAN", "DALAM_PERJALANAN", departedThreeDaysAgo, "Pengiriman diberangkatkan", departedThreeDaysAgo));
			r.save(new RiwayatStatusPengiriman("RSP0112", sample, "DALAM_PERJALANAN", "DITERIMA", sample.getUpdatedAt(), "Porsi diterima lengkap", sample.getUpdatedAt()));
		}
    }

    private static OffsetDateTime atJakarta(LocalDate date, int hour) {
        return date.atTime(hour, 0).atOffset(ZoneOffset.ofHours(7));
    }

}

