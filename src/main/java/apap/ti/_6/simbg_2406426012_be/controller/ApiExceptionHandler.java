package apap.ti._6.simbg_2406426012_be.controller;

import apap.ti._6.simbg_2406426012_be.dto.response.BaseResponseDTO;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<BaseResponseDTO<?>> notFound(Exception e) {
        return ResponseEntity.status(404).body(BaseResponseDTO.of(404, e.getMessage(), null));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<BaseResponseDTO<?>> conflict(Exception e) {
        return ResponseEntity.status(409).body(BaseResponseDTO.of(409, e.getMessage(), null));
    }

    @ExceptionHandler({ IllegalArgumentException.class, java.time.DateTimeException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class })
    public ResponseEntity<BaseResponseDTO<?>> badRequest(Exception e) {
        return ResponseEntity.badRequest().body(BaseResponseDTO.of(400, e.getMessage(), null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponseDTO<?>> internalError(Exception e) {
        return ResponseEntity.status(500).body(BaseResponseDTO.of(500, "Terjadi kesalahan internal", null));
    }
}
