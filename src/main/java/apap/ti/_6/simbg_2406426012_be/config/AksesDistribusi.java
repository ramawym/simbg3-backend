package apap.ti._6.simbg_2406426012_be.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.RequestAttributes;
import apap.ti._6.simbg_2406426012_be.model.Sekolah;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;

@Component
public class AksesDistribusi {
    private static final Set<Role> PEMBACA_LAPORAN = Set.of(Role.ADMIN, Role.KOORDINATOR_BGN, Role.KEPALA_SPPG);
    static final String ATRIBUT_AKTOR = AksesDistribusi.class.getName() + ".aktor";
    private final byte[] secret;
    private final ObjectMapper mapper;

    public AksesDistribusi(@Value("${JWT_SECRET:}") String secret, ObjectMapper mapper) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.mapper = mapper;
    }

    public boolean bolehKelolaDapur(String authorization) {
        return Role.ADMIN == aktor(authorization).role();
    }

    public void wajibAdmin(String authorization) {
        if (!bolehKelolaDapur(authorization)) {
            throw new Terlarang();
        }
    }

    public String cakupanLaporan(String authorization, String dapurDiminta) {
        Aktor aktor = aktor(authorization);
        if (!PEMBACA_LAPORAN.contains(aktor.role())) {
            throw new Terlarang();
        }
        if (Role.KEPALA_SPPG != aktor.role()) {
            return dapurDiminta;
        }
        if (aktor.dapurId().isBlank() || (dapurDiminta != null && !dapurDiminta.equals(aktor.dapurId()))) {
            throw new Terlarang();
        }
        return aktor.dapurId();
    }

    Aktor aktor(String authorization) {
        Aktor terverifikasi = aktorSaatIni();
        if (terverifikasi != null) {
            return terverifikasi;
        }
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7) || secret.length < 32) {
            throw new Unauthorized();
        }

        String[] parts = authorization.substring(7).split("\\.", -1);
        if (parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty() || parts[2].isEmpty()) {
            throw new Unauthorized();
        }

        try {
            Base64.Decoder decoder = Base64.getUrlDecoder();
            JsonNode header = mapper.readTree(decoder.decode(parts[0]));
            if (!"HS256".equals(teks(header, "alg")) || header.has("crit") || header.has("b64")) {
                throw new Unauthorized();
            }

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] expected = mac.doFinal((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            if (!MessageDigest.isEqual(expected, decoder.decode(parts[2]))) {
                throw new Unauthorized();
            }

            JsonNode claims = mapper.readTree(decoder.decode(parts[1]));
            long now = Instant.now().getEpochSecond();
            JsonNode expires = claims.path("exp");
            JsonNode notBefore = claims.path("nbf");
            if (!expires.isIntegralNumber() || !expires.canConvertToLong() || expires.longValue() <= now
                    || (!notBefore.isMissingNode() && (!notBefore.isIntegralNumber()
                            || !notBefore.canConvertToLong() || notBefore.longValue() > now))) {
                throw new Unauthorized();
            }
            String subject = teks(claims, "sub");
            String role = teks(claims, "role");
            if (subject.isBlank() || role.isBlank()) {
                throw new Unauthorized();
            }
            Role peran;
            try {
                peran = Role.valueOf(role);
            } catch (IllegalArgumentException e) {
                throw new Terlarang();
            }
            Aktor hasil = new Aktor(subject, peran, teks(claims, "nama"), teks(claims, "dapurId"));
            if (hasil.bercakupanDapur() && hasil.dapurId().isBlank()) {
                throw new Terlarang();
            }
            return hasil;
        } catch (IllegalArgumentException | GeneralSecurityException | JacksonException e) {
            throw new Unauthorized();
        }
    }

    private String teks(JsonNode claims, String field) {
        JsonNode value = claims.path(field);
        return value.isString() ? value.asString() : "";
    }

    public static Aktor aktorSaatIni() {
        var request = RequestContextHolder.getRequestAttributes();
        return request == null ? null : (Aktor) request.getAttribute(ATRIBUT_AKTOR, RequestAttributes.SCOPE_REQUEST);
    }

    public static String filterDapur(String diminta) {
        Aktor aktor = aktorSaatIni();
        if (aktor == null || !aktor.bercakupanDapur()) {
            return diminta;
        }
        if (diminta != null && !diminta.isBlank()) {
            wajibDapur(diminta);
        }
        return aktor.dapurId();
    }

    public static boolean bolehDapur(String dapurId) {
        Aktor aktor = aktorSaatIni();
        return aktor == null || !aktor.bercakupanDapur() || aktor.dapurId().equals(dapurId);
    }

    public static void wajibDapur(String dapurId) {
        if (!bolehDapur(dapurId)) {
            throw new Terlarang();
        }
    }

    public static boolean bolehSekolah(Sekolah sekolah) {
        Aktor aktor = aktorSaatIni();
        if (aktor == null) {
            return true;
        }
        if (aktor.role() == Role.OPERATOR_SEKOLAH) {
            return aktor.id().equals(sekolah.getOperatorSekolahId());
        }
        String dapurId = sekolah.getDapur() == null ? null : sekolah.getDapur().getId();
        return bolehDapur(dapurId) || (dapurId == null && aktor.role() == Role.KEPALA_SPPG);
    }

    public enum Role { ADMIN, KOORDINATOR_BGN, KEPALA_SPPG, PETUGAS_SPPG, OPERATOR_SEKOLAH }

    public record Aktor(String id, Role role, String nama, String dapurId) {
        public boolean bercakupanDapur() {
            return role == Role.KEPALA_SPPG || role == Role.PETUGAS_SPPG;
        }
    }

    public static final class Unauthorized extends RuntimeException {
        private Unauthorized() {
            super("Unauthorized. Silakan login terlebih dahulu");
        }
    }

    public static final class Terlarang extends RuntimeException {
        public Terlarang() {
            super("Anda tidak memiliki akses ke resource ini.");
        }
    }
}
