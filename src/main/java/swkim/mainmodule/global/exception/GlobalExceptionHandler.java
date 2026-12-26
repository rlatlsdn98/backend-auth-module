package swkim.mainmodule.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.UUID;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException ex) {

        ErrorCode error = ex.getErrorCode();
        String traceId = MDC.get("traceId");

        log.warn("code={}",error.name());

        return ResponseEntity.status(error.getStatus()).body(ErrorResponse.of(error, traceId));

    }

}
