package com.badmintonhub.adapter.security.config;

import com.badmintonhub.domain.employee.Role;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

@Configuration
class SecurityConfig {

    private static final String ROLE_ADMIN = Role.ADMIN.name();
    private static final String ROLE_MANAGER = Role.MANAGER.name();
    private static final String ROLE_CASHIER = Role.CASHIER.name();

    private final Environment environment;

    SecurityConfig(final Environment environment) {
        this.environment = environment;
    }

    @Bean
    SecurityFilterChain securityFilterChain(final HttpSecurity http) {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(devOnlyPaths()).permitAll()
                        .requestMatchers(SecurityConstants.PUBLIC_ENDPOINTS).permitAll()
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKINGS_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER, ROLE_CASHIER)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CHECK_IN_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER, ROLE_CASHIER)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_SERVICE_ITEMS_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER, ROLE_CASHIER)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CHECK_OUT_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER, ROLE_CASHIER)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_PROMOTION_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER, ROLE_CASHIER)
                        .requestMatchers(HttpMethod.POST, SecurityConstants.BOOKING_CANCEL_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER, ROLE_CASHIER)
                        .requestMatchers(HttpMethod.GET, SecurityConstants.GENERAL_GET_ENDPOINTS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER, ROLE_CASHIER)
                        .requestMatchers(HttpMethod.GET, SecurityConstants.DAILY_REVENUE_REPORT_PATH)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER)
                        .requestMatchers(SecurityConstants.ADMIN_EMPLOYEES_PATH)
                        .hasRole(ROLE_ADMIN)
                        .requestMatchers(SecurityConstants.ADMIN_AND_MANAGER_PATHS)
                        .hasAnyRole(ROLE_ADMIN, ROLE_MANAGER)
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
                ? SecurityConstants.DEV_ONLY_ENDPOINTS
                : new String[0];
    }
}
