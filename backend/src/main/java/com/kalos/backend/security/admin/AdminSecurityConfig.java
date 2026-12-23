package com.kalos.backend.security.admin;

import com.kalos.backend.security.RateLimitFilter;
import com.kalos.backend.security.RestAccessDeniedHandler;
import com.kalos.backend.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Set;

/**
 * Chaîne dédiée à /api/v1/admin/** : isolée de la chaîne mobile/webhooks (qui reste en denyAll hors périmètre).
 * Règle de base : tout endpoint admin exige un rôle ; les @PreAuthorize des contrôleurs affinent par rôle.
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class AdminSecurityConfig {

    private static final String ADMIN_PATTERN = "/api/v1/admin/**";
    private static final String LOGIN = "/api/v1/admin/auth/login";
    private static final String REFRESH = "/api/v1/admin/auth/refresh";
    private static final String LOGOUT = "/api/v1/admin/auth/logout";
    private static final Set<String> CREDENTIAL_PATHS = Set.of(LOGIN, REFRESH, LOGOUT);

    private final AdminJwtService adminJwtService;
    private final AdminJwtAuthenticationConverter jwtAuthenticationConverter;
    private final RateLimitFilter rateLimitFilter;
    private final RestAccessDeniedHandler restAccessDeniedHandler;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    @Bean
    @Order(1)
    public SecurityFilterChain adminFilterChain(HttpSecurity http) throws Exception {
        // Sur login/refresh/logout, un en-tête Authorization éventuel (access token expiré) est ignoré :
        // il ne doit pas provoquer un 401 avant même la lecture du corps.
        DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();
        BearerTokenResolver resolver = request ->
                CREDENTIAL_PATHS.contains(request.getRequestURI()) ? null : defaultResolver.resolve(request);

        http
                .securityMatcher(ADMIN_PATTERN)
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, LOGIN, REFRESH, LOGOUT).permitAll()
                        .requestMatchers("/api/v1/admin/auth/totp/**").hasAuthority(AdminAuthorities.TOTP_ENROLLMENT)
                        .anyRequest().hasAnyRole("SUPER_ADMIN", "FINANCE_OPERATOR", "COMPLIANCE_OFFICER", "SUPPORT_READ_ONLY"))
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(resolver)
                        .jwt(jwt -> jwt
                                .decoder(adminJwtService.decoder())
                                .jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(restAuthenticationEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(restAuthenticationEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler))
                .headers(h -> h
                        .frameOptions(f -> f.deny())
                        .contentTypeOptions(c -> { }))
                .addFilterBefore(rateLimitFilter, BearerTokenAuthenticationFilter.class);

        return http.build();
    }
}