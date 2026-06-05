package com.badmintonhub.adapter.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.Arrays;
import java.util.List;

@Configuration
class SecurityConfig {

    private final Environment environment;

    SecurityConfig(final Environment environment) {
        this.environment = environment;
    }

    @Bean
    SecurityFilterChain securityFilterChain(final HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(devOnlyPaths()).permitAll()
                        .requestMatchers(
                                "/api/v1/health",
                                "/api/v1/auth/login",
                                "/actuator/health"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings")
                        .hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings/*/check-in")
                        .hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings/*/service-items")
                        .hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings/*/check-out")
                        .hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings/*/promotion")
                        .hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings/*/cancel")
                        .hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/courts",
                                "/api/v1/service-items",
                                "/api/v1/promotions/available",
                                "/api/v1/bookings/*",
                                "/api/v1/schedules")
                        .hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/daily-revenue")
                        .hasAnyRole("ADMIN", "MANAGER")
                        .requestMatchers("/api/v1/admin/employees/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/courts/**", "/api/v1/admin/service-items/**",
                                "/api/v1/admin/promotions/**")
                        .hasAnyRole("ADMIN", "MANAGER")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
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
                ? new String[]{"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"}
                : new String[0];
    }
}
