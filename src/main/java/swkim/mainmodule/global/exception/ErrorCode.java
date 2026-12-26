package swkim.mainmodule.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    AUTH_REQUIRED(
            HttpStatus.UNAUTHORIZED,
            "로그인이 필요합니다."
    ),

    ACCESS_DENIED(
            HttpStatus.FORBIDDEN,
            "접근 권한이 없습니다."
    ),

    CSRF_INVALID(
            HttpStatus.FORBIDDEN,
            "요청을 확인할 수 없습니다. 다시 시도해 주세요."
    );

    private final HttpStatus status;
    private final String message;

}
