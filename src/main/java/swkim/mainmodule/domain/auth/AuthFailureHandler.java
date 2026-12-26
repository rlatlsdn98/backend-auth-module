package swkim.mainmodule.domain.auth;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class AuthFailureHandler implements AuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        String errorCode = "login_failed";

        if(exception instanceof OAuth2AuthenticationException oauthException) {
            errorCode = switch (oauthException.getError().getErrorCode()) {
                case "account_suspended" -> "account_suspended";
                case "account_unavailable" -> "account_unavailable";
                case "access_denied" -> "access_denied";
                default -> "login_failed";
            };
        }

        response.sendRedirect("/login?error=" + errorCode);

    }
}
