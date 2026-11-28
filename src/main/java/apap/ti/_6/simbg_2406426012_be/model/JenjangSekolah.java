package apap.ti._6.simbg_2406426012_be.model;

import java.util.Locale;

public enum JenjangSekolah {
    SD, SMP, SMA_SMK;

    public static JenjangSekolah dari(String nilai) {
        if (nilai == null) {
            return null;
        }
        return switch (nilai.strip().toUpperCase(Locale.ROOT)) {
            case "SD" -> SD;
            case "SMP" -> SMP;
            case "SMA_SMK", "SMA/SMK", "SMA", "SMK" -> SMA_SMK;
            default -> null;
        };
    }

    public static JenjangSekolah wajib(String nilai) {
        JenjangSekolah jenjang = dari(nilai);
        if (jenjang == null) {
            throw new IllegalArgumentException("Jenjang sekolah harus SD, SMP, atau SMA_SMK");
        }
        return jenjang;
    }
}
