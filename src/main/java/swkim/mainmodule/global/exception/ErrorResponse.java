package swkim.mainmodule.global.exception;

public record ErrorResponse(
        String code,
        String message,
        String traceId
) {

    public static ErrorResponse of(ErrorCode error, String traceId) {
        return new ErrorResponse(error.name(), error.getMessage(), traceId);
    }
}
