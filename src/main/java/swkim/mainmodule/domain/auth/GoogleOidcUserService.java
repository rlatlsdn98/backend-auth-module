package swkim.mainmodule.domain.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import org.springframework.util.StringUtils;
import swkim.mainmodule.domain.user.User;
import swkim.mainmodule.domain.user.UserService;
import swkim.mainmodule.domain.user.exception.AccountSuspendedException;
import swkim.mainmodule.domain.user.exception.UserNotFoundException;

import java.util.HashSet;

@Service
@RequiredArgsConstructor
public class GoogleOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final OidcUserService delegate = new OidcUserService();
    private final UserService userService;

    @Override
    public OidcUser loadUser(OidcUserRequest request) {
        var registration = request.getClientRegistration();
        String issuer = registration.getProviderDetails().getIssuerUri();
        if (!"google".equals(registration.getRegistrationId()) || !StringUtils.hasText(issuer)) {
            throw new OAuth2AuthenticationException("invalid_provider");
        }

        OidcUser google = delegate.loadUser(request);
        String subject = request.getIdToken().getSubject();
        String email = google.getEmail();
        if (!StringUtils.hasText(subject) || !StringUtils.hasText(email)
                || !Boolean.TRUE.equals(google.getEmailVerified())) {
            throw new OAuth2AuthenticationException("invalid_google_account");
        }

        User user;
        try {
            user = userService.loginOrRegister(issuer, subject, email, google.getFullName());
        } catch (AccountSuspendedException ex) {
            throw new OAuth2AuthenticationException(new OAuth2Error("account_suspended"), ex);
        } catch (DataAccessException | TransactionException | UserNotFoundException ex) {
            throw new OAuth2AuthenticationException(new OAuth2Error("account_unavailable"), ex);
        }

        var authorities = new HashSet<GrantedAuthority>(google.getAuthorities());
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        return new DefaultOidcUser(authorities, google.getIdToken(), google.getUserInfo());
    }
}
