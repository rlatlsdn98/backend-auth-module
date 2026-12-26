package swkim.mainmodule.domain.auth;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.util.UriComponentsBuilder;
import swkim.mainmodule.domain.user.UserRepository;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.security.oauth2.client.provider.google.user-info-uri=",
        "spring.security.oauth2.client.registration.google.client-id=test",
        "spring.security.oauth2.client.registration.google.client-secret=test",
        "spring.security.oauth2.client.registration.google.scope=openid"
})
class GoogleLoginTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokens;
    @MockitoBean JwtDecoderFactory<ClientRegistration> decoders;

    @ParameterizedTest
    @CsvSource({
            "true, false, success",
            "false, false, invalid_google_account",
            "true, true, account_suspended"
    })
    void googleCallback(boolean verified, boolean suspended, String result) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var start = mvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection()).andReturn();
        var session = (MockHttpSession) start.getRequest().getSession();
        var params = UriComponentsBuilder.fromUriString(start.getResponse().getRedirectedUrl())
                .build().getQueryParams();
        String issuer = "https://accounts.google.com";
        String subject = UUID.randomUUID().toString();
        // Only the provider responses are simulated. The real filter chain handles the callback.
        when(tokens.getTokenResponse(any())).thenReturn(OAuth2AccessTokenResponse.withToken("test")
                .tokenType(OAuth2AccessToken.TokenType.BEARER).scopes(Set.of("openid"))
                .additionalParameters(Map.of("id_token", "test-id")).build());
        when(decoders.createDecoder(any())).thenReturn(token -> Jwt.withTokenValue(token)
                .header("alg", "RS256").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300))
                .issuer(issuer).subject(subject).claim("nonce", params.getFirst("nonce"))
                .claim("email", "login@example.invalid").claim("email_verified", verified)
                .claim("name", "Login Test").build());

        try {
            if (suspended) {
                jdbc.update("""
                        insert into users (issuer, subject, email, role, status, last_login_at, created_at, updated_at)
                        values (?, ?, 'old@example.invalid', 'USER', 'SUSPENDED', now(), now(), now())
                        """, issuer, subject);
            }
            var callback = mvc.perform(
                            get("/login/oauth2/code/google").session(session)
                                    .param("code", "test")
                                    .param("state", URLDecoder.decode(
                                            params.getFirst("state"), StandardCharsets.UTF_8)))
                    .andExpect(status().is3xxRedirection())
                    .andReturn();

            String location = callback.getResponse().getRedirectedUrl();
            if (!"success".equals(result)) {
                String error = suspended
                        ? "account_suspended"
                        : "login_failed";

                assertThat(location).isEqualTo("/login?error=" + error);

                assertThat(session.getAttribute(SPRING_SECURITY_CONTEXT_KEY))
                        .isNull();

                var existing = users.findByIssuerAndSubject(issuer, subject);

                if (suspended) {
                    assertThat(existing.orElseThrow().getEmail())
                            .isEqualTo("old@example.invalid");
                } else {
                    assertThat(existing).isEmpty();
                }

                return;
            }
            assertThat(location).isEqualTo("/");
            var security = (SecurityContext) session.getAttribute(SPRING_SECURITY_CONTEXT_KEY);
            assertThat(security).isNotNull();
            assertThat(security.getAuthentication().getAuthorities())
                    .extracting("authority").contains("ROLE_USER");
            var account = users.findByIssuerAndSubject(issuer, subject).orElseThrow();
            assertThat(account.getEmail()).isEqualTo("login@example.invalid");
            assertThat(account.getDisplayName()).isEqualTo("Login Test");
            mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
            mvc.perform(get("/api/unregistered").session(session)).andExpect(status().isForbidden());
            mvc.perform(get("/internal/accounts").session(session)).andExpect(status().isForbidden());
            mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isForbidden());
            mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
            mvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                    .andExpect(status().isNoContent());
            assertThat(session.isInvalid()).isTrue();
        } finally {
            users.findByIssuerAndSubject(issuer, subject).ifPresent(users::delete);
        }
    }
}
