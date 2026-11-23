package apap.ti._6.simbg_2406426012_be.config;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public final class WaktuDistribusi {
    private static final ZoneOffset WIB = ZoneOffset.ofHours(7);

    private WaktuDistribusi() {
    }

    public static OffsetDateTime now() {
        return OffsetDateTime.now(WIB);
    }

    public static LocalDate hariIni() {
        return LocalDate.now(WIB);
    }

    public static OffsetDateTime wib(OffsetDateTime waktu) {
        return waktu == null ? null : waktu.withOffsetSameInstant(WIB);
    }
}
