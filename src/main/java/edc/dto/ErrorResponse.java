package edc.dto;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.Map;

@Data
public class ErrorResponse {
    private String error;
    private String message;
    private Map<String, Object> details;
    private OffsetDateTime timestamp = OffsetDateTime.now();
    private int status;
}
