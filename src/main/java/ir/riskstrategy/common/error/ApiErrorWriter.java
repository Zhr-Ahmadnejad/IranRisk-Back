package ir.riskstrategy.common.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Component
public class ApiErrorWriter {

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ApiErrorWriter(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public ApiErrorResponse body(HttpStatus status, ErrorCode code, String message, List<FieldErrorDetail> fieldErrors, String path) {
        return new ApiErrorResponse(
                Instant.now(clock),
                status.value(),
                code.name(),
                message,
                fieldErrors,
                path
        );
    }

    public void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, ErrorCode code, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), body(status, code, message, List.of(), request.getRequestURI()));
    }
}
