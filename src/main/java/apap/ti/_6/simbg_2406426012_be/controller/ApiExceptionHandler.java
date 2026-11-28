package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.config.InternalApiKey.InvalidKeyException;
import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Terlarang;
import apap.ti._6.simbg_2406426012_be.config.AksesDistribusi.Unauthorized;
import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.util.*;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler({InvalidKeyException.class, Unauthorized.class})
    public ResponseEntity<BaseResponseDTO<?>> unauthorized(Exception e) {
        return ResponseEntity.status(401).body(BaseResponseDTO.of(401, e.getMessage(), null));
    }

    @ExceptionHandler(Terlarang.class)
    public ResponseEntity<BaseResponseDTO<?>> forbidden(Terlarang e) {
        return ResponseEntity.status(403).body(BaseResponseDTO.of(403, e.getMessage(), null));
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<BaseResponseDTO<?>> responseStatus(org.springframework.web.server.ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode())
                .body(BaseResponseDTO.of(e.getStatusCode().value(), e.getReason(), null));
    }

    @ExceptionHandler({NoSuchElementException.class, NoResourceFoundException.class})
    public ResponseEntity<BaseResponseDTO<?>> notFound(Exception e) {
        return ResponseEntity.status(404).body(BaseResponseDTO.of(404, e.getMessage(), null));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<BaseResponseDTO<?>> conflict(Exception e) {
        return ResponseEntity.status(409).body(BaseResponseDTO.of(409, e.getMessage(), null));
    }

    @ExceptionHandler({ IllegalArgumentException.class, java.time.DateTimeException.class,
            MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class })
    public ResponseEntity<BaseResponseDTO<?>> badRequest(Exception e) {
        return ResponseEntity.badRequest().body(BaseResponseDTO.of(400, e.getMessage(), null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<BaseResponseDTO<?>> methodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(405).headers(e.getHeaders())
                .body(BaseResponseDTO.of(405, e.getMessage(), null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponseDTO<?>> internalError(Exception e) {
        return ResponseEntity.status(500).body(BaseResponseDTO.of(500, "Terjadi kesalahan internal", null));
    }
}
