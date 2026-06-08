package com.badmintonhub.adapter.security.config;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.badmintonhub.domain.shared.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

@Configuration
class SecurityConfig {

    private static final String ROLE_ADMIN = VaiTro.ADMIN.name();
    private static final String ROLE_QUAN_LY = VaiTro.QUAN_LY.name();
    private static final String ROLE_THU_NGAN = VaiTro.THU_NGAN.name();

    private final Environment environment;

    SecurityConfig(final Environment environment) {
        this.environment = environment;
    }

    @Bean
    SecurityFilterChain securityFilterChain(final HttpSecurity http) {
        return http
                .cors(cors -> {
                })
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(devOnlyPaths()).permitAll()
                        .requestMatchers(SecurityConstants.PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKINGS_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CHECK_IN_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_SERVICE_ITEMS_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CHECK_OUT_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_PROMOTION_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CANCEL_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN)
                        .requestMatchers(HttpMethod.GET, SecurityConstants.GENERAL_GET_ENDPOINTS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN)
                        .requestMatchers(HttpMethod.GET, SecurityConstants.REPORT_ENDPOINTS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY)
                        .requestMatchers(SecurityConstants.ADMIN_EMPLOYEES_PATH)
                        .hasRole(ROLE_ADMIN)
                        .requestMatchers(SecurityConstants.ADMIN_AND_QUAN_LY_PATHS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY)
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                writeFailure(response, HttpServletResponse.SC_UNAUTHORIZED,
                                        ErrorCode.UNAUTHORIZED.name(), "Authentication is required"))
                        .accessDeniedHandler((request, response, exception) ->
                                writeFailure(response, HttpServletResponse.SC_FORBIDDEN,
                                        ErrorCode.FORBIDDEN.name(), "Access is denied")))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        final CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key", "X-Request-Id"));
        configuration.setExposedHeaders(List.of("X-Request-Id"));
        configuration.setAllowCredentials(true);

        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private List<String> allowedOrigins() {
        final String configured = environment.getProperty("app.cors.allowed-origins");
        if (configured != null && !configured.isBlank()) {
            return Arrays.stream(configured.split(","))
                    .map(String::trim)
                    .filter(origin -> !origin.isBlank())
                    .toList();
        }
        return List.of(
                "http://localhost:4200",
                "http://127.0.0.1:4200",
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "http://localhost:3000");
    }

    private Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter() {
        final JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::authorities);
        return converter;
    }

    private Collection<GrantedAuthority> authorities(final Jwt jwt) {
        final String role = jwt.getClaimAsString("role");
        return role == null ? List.of() : List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private String[] devOnlyPaths() {
        return Arrays.asList(environment.getActiveProfiles()).contains("dev")
                ? SecurityConstants.DEV_ONLY_ENDPOINTS
                : new String[0];
    }

    private void writeFailure(final HttpServletResponse response, final int status,
                              final String code, final String message) throws IOException {
        final ApiResponse<Void> body = ApiResponse.failure(code, message);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"success":false,"code":"%s","message":"%s","data":null,"timestamp":"%s"}"""
                .formatted(escape(body.code()), escape(body.message()), body.timestamp()));
    }

    private String escape(final String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}


