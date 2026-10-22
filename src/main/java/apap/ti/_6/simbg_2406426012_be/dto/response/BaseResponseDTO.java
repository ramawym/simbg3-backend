package apap.ti._6.simbg_2406426012_be.dto.response;

import java.time.OffsetDateTime;

public class BaseResponseDTO<T> {
    private int status;
    private String message;
    private OffsetDateTime timestamp;
    private T data;

    public BaseResponseDTO() {
    }

    public BaseResponseDTO(int s, String m, T d) {
        status = s;
        message = m;
        data = d;
        timestamp = OffsetDateTime.now();
    }

    public static <T> BaseResponseDTO<T> of(int s, String m, T d) {
        return new BaseResponseDTO<>(s, m, d);
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public T getData() {
        return data;
    }
}
