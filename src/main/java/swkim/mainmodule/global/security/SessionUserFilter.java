package swkim.mainmodule.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import swkim.mainmodule.domain.auth.SessionUserValidator;
import swkim.mainmodule.global.exception.BusinessException;

import java.io.IOException;

@RequiredArgsConstructor
public class SessionUserFilter extends OncePerRequestFilter {

    private final SessionUserValidator validator;
    private final SecurityErrorWriter errorWriter;

    private final SecurityContextLogoutHandler logout = new SecurityContextLogoutHandler();
    private final PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !paths.matcher("/api/**").matches(request)
                || paths.matcher(HttpMethod.GET, "/api/auth/csrf").matches(request)
                || paths.matcher(HttpMethod.POST, "/api/auth/logout").matches(request);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        var auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth instanceof OAuth2AuthenticationToken oauth && oauth.isAuthenticated()) {
            try {
                request.setAttribute("currentUser", validator.validate(oauth));
            } catch (BusinessException e) {
                logout.logout(request, response, oauth);
                errorWriter.write(response, e.getErrorCode());
                return;
            }

        }

        chain.doFilter(request, response);

    }
}
