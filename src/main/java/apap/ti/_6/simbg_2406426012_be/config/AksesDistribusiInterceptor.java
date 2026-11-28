package apap.ti._6.simbg_2406426012_be.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AksesDistribusiInterceptor implements HandlerInterceptor {
    private final AksesDistribusi akses;

    public AksesDistribusiInterceptor(AksesDistribusi akses) {
        this.akses = akses;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        var aktor = akses.aktor(request.getHeader(HttpHeaders.AUTHORIZATION));
        if (handler instanceof HandlerMethod method) {
            AksesRole izin = method.getMethodAnnotation(AksesRole.class);
            if (izin == null) {
                izin = method.getBeanType().getAnnotation(AksesRole.class);
            }
            if (izin != null && !Arrays.asList(izin.value()).contains(aktor.role())) {
                throw new AksesDistribusi.Terlarang();
            }
        }
        request.setAttribute(AksesDistribusi.ATRIBUT_AKTOR, aktor);
        return true;
    }
}
