package com.badmintonhub.adapter.security.config;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.adapter.security.ratelimit.RateLimitingFilter;
import com.badmintonhub.application.shared.DemoVulnerabilities;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.badmintonhub.domain.shared.ErrorCode;
import jakarta.servlet.DispatcherType;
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
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Cấu hình bảo mật: - Stateless JWT (Bearer header, không dùng cookie) => CSRF không áp dụng nên tắt có chủ đích. -
 * RBAC: CUSTOMER chỉ truy cập /api/v1/customer/**; mọi endpoint còn lại mặc định chỉ dành cho nhân viên
 * (deny-by-default). - CORS whitelist theo biến môi trường APP_CORS_ALLOWED_ORIGINS. - HTTP security headers (HSTS,
 * CSP, X-Frame-Options, nosniff, Referrer-Policy, Permissions-Policy, COOP/CORP). - Rate limiting theo IP.
 */
@Configuration
class SecurityConfig {

    private static final String ROLE_ADMIN = VaiTro.ADMIN.name();
    private static final String ROLE_QUAN_LY = VaiTro.QUAN_LY.name();
    private static final String ROLE_THU_NGAN = VaiTro.THU_NGAN.name();
    private static final String ROLE_CUSTOMER = "CUSTOMER";
    private static final Set<String> KNOWN_ROLES = Set.of(ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN, ROLE_CUSTOMER);

    private final Environment environment;
    private final DemoVulnerabilities demo;

    SecurityConfig(final Environment environment, final DemoVulnerabilities demo) {
        this.environment = environment;
        this.demo = demo;
    }

    @Bean
    SecurityFilterChain securityFilterChain(final HttpSecurity http) {
        final String[] staff = {ROLE_ADMIN, ROLE_QUAN_LY, ROLE_THU_NGAN};
        return http
                .cors(cors -> {
                })
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .headers(headers -> {
                    if (demo.weakBrowserSecurity()) {
                        // Stack demo lỗ hổng: không gửi header bảo mật nào.
                        headers.disable();
                        return;
                    }
                    headers.contentTypeOptions(contentType -> {
                    });
                    headers.frameOptions(frame -> frame.deny());
                    headers.httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true)
                            .maxAgeInSeconds(Duration.ofDays(365).toSeconds()));
                    headers.referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER));
                    if (!isDev()) {
                        headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'"));
                    }
                    headers.addHeaderWriter(new StaticHeadersWriter("Permissions-Policy",
                            "camera=(), microphone=(), geolocation=(), payment=()"));
                    headers.addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Opener-Policy", "same-origin"));
                    headers.addHeaderWriter(new StaticHeadersWriter("Cross-Origin-Resource-Policy", "same-site"));
                    headers.addHeaderWriter(new StaticHeadersWriter("Cache-Control", "no-store"));
                })
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.ASYNC)
                        .permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll()
                        .requestMatchers(devOnlyPaths())
                        .permitAll()
                        .requestMatchers(SecurityConstants.PUBLIC_ENDPOINTS)
                        .permitAll()
                        .requestMatchers(SecurityConstants.CUSTOMER_PATHS)
                        .hasRole(ROLE_CUSTOMER)
                        .requestMatchers(SecurityConstants.ADMIN_ONLY_PATHS)
                        .hasRole(ROLE_ADMIN)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKINGS_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.POST, "/api/v1/khachhangs")
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.PUT, SecurityConstants.KHACH_HANG_WRITE_PATHS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY)
                        .requestMatchers(HttpMethod.PATCH, SecurityConstants.KHACH_HANG_WRITE_PATHS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CHECK_IN_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_SERVICE_ITEMS_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CHECK_OUT_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_PROMOTION_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CANCEL_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.PUT, SecurityConstants.BOOKING_SCHEDULE_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.PAYMENT_INTENTS_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.GET, SecurityConstants.PAYMENT_INTENTS_DETAIL_PATH)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.GET, SecurityConstants.GENERAL_GET_ENDPOINTS)
                        .hasAnyRole(staff)
                        .requestMatchers(HttpMethod.GET, SecurityConstants.REPORT_ENDPOINTS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY)
                        .requestMatchers(SecurityConstants.ADMIN_AND_QUAN_LY_PATHS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_QUAN_LY)
                        .anyRequest()
                        .hasAnyRole(staff))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) -> writeFailure(response,
                                HttpServletResponse.SC_UNAUTHORIZED,
                                ErrorCode.UNAUTHORIZED.name(),
                                "Authentication is required"))
                        .accessDeniedHandler((request, response, exception) -> writeFailure(response,
                                HttpServletResponse.SC_FORBIDDEN,
                                ErrorCode.FORBIDDEN.name(),
                                "Access is denied")))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint((request, response, exception) -> writeFailure(response,
                                HttpServletResponse.SC_UNAUTHORIZED,
                                ErrorCode.UNAUTHORIZED.name(),
                                "Invalid or expired token")))
                .addFilterAfter(rateLimitingFilter(), CorsFilter.class)
                .build();
    }

    private RateLimitingFilter rateLimitingFilter() {
        return new RateLimitingFilter(Clock.systemUTC(),
                environment.getProperty("badmintonhub.rate-limit.login-per-minute", Integer.class, 5),
                environment.getProperty("badmintonhub.rate-limit.register-per-15-min", Integer.class, 10),
                environment.getProperty("badmintonhub.rate-limit.resend-email-per-15-min", Integer.class, 3),
                environment.getProperty("badmintonhub.rate-limit.api-per-minute", Integer.class, 300));
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        final CorsConfiguration configuration = new CorsConfiguration();
        if (demo.weakBrowserSecurity()) {
            // Stack demo lỗ hổng: trang web của bất kỳ ai cũng gọi được API bằng trình duyệt của nạn nhân.
            configuration.setAllowedOriginPatterns(List.of("*"));
        } else {
            configuration.setAllowedOrigins(allowedOrigins());
        }
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization",
                "Content-Type",
                "Idempotency-Key",
                "X-Request-Id",
                "X-Webhook-Secret"));
        configuration.setExposedHeaders(List.of("X-Request-Id", "Retry-After"));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(Duration.ofHours(1));

        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private List<String> allowedOrigins() {
        final String configured = environment.getProperty("app.cors.allowed-origins");
        if (configured != null && !configured.isBlank()) {
            return Arrays.stream(configured.split(","))
                    .map(String::trim)
                    .filter(origin -> !origin.isBlank() && !"*".equals(origin))
                    .toList();
        }
        return List.of("http://localhost:4200",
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
        if (role == null || !KNOWN_ROLES.contains(role)) {
            return List.of();
        }
        if (demo.brokenAccessControl() && ROLE_CUSTOMER.equals(role)) {
            // Stack demo lỗ hổng: API nhân viên chỉ kiểm tra "đã đăng nhập", nên token khách cũng dùng được.
            return List.of(new SimpleGrantedAuthority("ROLE_" + role),
                    new SimpleGrantedAuthority("ROLE_" + ROLE_THU_NGAN),
                    new SimpleGrantedAuthority("ROLE_" + ROLE_QUAN_LY));
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private boolean isDev() {
        return Arrays.asList(environment.getActiveProfiles()).contains("dev");
    }

    private String[] devOnlyPaths() {
        return isDev() ? SecurityConstants.DEV_ONLY_ENDPOINTS : new String[0];
    }

    private void writeFailure(final HttpServletResponse response,
                              final int status,
                              final String code,
                              final String message) throws IOException {
        final ApiResponse<Void> body = ApiResponse.failure(code, message);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"success":false,"code":"%s","message":"%s","data":null,"timestamp":"%s"}""".formatted(escape(body.code()),
                escape(body.message()),
                body.timestamp()));
    }

    private String escape(final String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
