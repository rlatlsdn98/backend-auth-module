package swkim.mainmodule.domain.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;
import swkim.mainmodule.domain.user.User;
import swkim.mainmodule.domain.user.UserService;
import swkim.mainmodule.global.exception.BusinessException;
import swkim.mainmodule.global.exception.ErrorCode;

import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SessionUserValidator {

    private final UserService userService;
    private final ClientRegistrationRepository registrations;

    public User validate(OAuth2AuthenticationToken auth) {
        var registration = registrations.findByRegistrationId(
                auth.getAuthorizedClientRegistrationId()
        );

        if (registration == null || !(auth.getPrincipal() instanceof OidcUser oidc)) {
            throw new BusinessException(ErrorCode.AUTH_REQUIRED);
        }

        String issuer = registration.getProviderDetails().getIssuerUri();

        User user = userService.findActiveUser(issuer, oidc.getSubject())
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCESS_DENIED));

        var roles = auth.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .filter(role -> role != null && role.startsWith("ROLE_"))
                .collect(Collectors.toSet());

        if (!roles.equals(Set.of("ROLE_" + user.getRole().name()))) {
            throw new BusinessException(ErrorCode.AUTH_REQUIRED);
        }

        return user;
    }
}
