package swkim.mainmodule.domain.auth.dto;


import org.springframework.security.web.csrf.CsrfToken;

public record CsrfResponse(
        String headerName,
        String token
) {

    public static CsrfResponse from(CsrfToken csrfToken) {
        return new CsrfResponse(
                csrfToken.getHeaderName(),
                csrfToken.getToken()
        );
    }
}
