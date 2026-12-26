package swkim.mainmodule.global.config;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import swkim.mainmodule.domain.auth.AuthFailureHandler;
import swkim.mainmodule.domain.auth.AuthSuccessHandler;
import swkim.mainmodule.domain.auth.GoogleOidcUserService;
import swkim.mainmodule.domain.auth.SessionUserValidator;
import swkim.mainmodule.global.exception.ErrorCode;
import swkim.mainmodule.global.security.ApiAccessDeniedHandler;
import swkim.mainmodule.global.security.ApiAuthenticationEntryPoint;
import swkim.mainmodule.global.security.SecurityErrorWriter;
import swkim.mainmodule.global.security.SessionUserFilter;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final GoogleOidcUserService googleOidcUserService;

    private final AuthSuccessHandler authSuccessHandler;
    private final AuthFailureHandler authFailureHandler;
    private final ApiAccessDeniedHandler apiAccessDeniedHandler;
    private final SecurityErrorWriter securityErrorWriter;

    private final ApiAuthenticationEntryPoint apiAuthenticationEntryPoint;
    private final ClientRegistrationRepository clientRegistrationRepository;
    private final SessionUserValidator sessionUserValidator;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{

        var resolver = new DefaultOAuth2AuthorizationRequestResolver(
                clientRegistrationRepository,
                "/oauth2/authorization"
        );

        resolver.setAuthorizationRequestCustomizer(builder ->
                builder.additionalParameters(params ->
                        params.put("prompt", "select_account")
                )
        );

        http
                .addFilterBefore(
                        new SessionUserFilter(
                                sessionUserValidator,
                                securityErrorWriter
                        ),
                        AuthorizationFilter.class
                )
                .authorizeHttpRequests(auth -> auth.
                requestMatchers(
                        "/oauth2/**",
                        "/login/oauth2/**"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/auth/csrf"
                ).permitAll()

                .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                .requestMatchers("/api/**", "/internal/**").denyAll()

                .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .authorizationEndpoint(authorization -> authorization
                                .authorizationRequestResolver(resolver)
                        )
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(googleOidcUserService)
                        )
                        .successHandler(authSuccessHandler)
                        .failureHandler(authFailureHandler)
                )
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) -> {
                            if (authentication == null) {
                                securityErrorWriter.write(response, ErrorCode.AUTH_REQUIRED);
                                return;
                            }
                            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                        })
                )
                .exceptionHandling(exception -> exception
                        .defaultAuthenticationEntryPointFor(
                                apiAuthenticationEntryPoint,
                                PathPatternRequestMatcher.withDefaults()
                                        .matcher("/api/**")
                        )
                        .defaultAccessDeniedHandlerFor(
                                apiAccessDeniedHandler,
                                PathPatternRequestMatcher.withDefaults()
                                        .matcher("/api/**")
                        )
                );

        return http.build();
    }

}
