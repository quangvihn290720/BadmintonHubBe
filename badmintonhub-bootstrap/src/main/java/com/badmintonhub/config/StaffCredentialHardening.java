package com.badmintonhub.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Migration V9 seed 3 tài khoản demo với mật khẩu công khai "admin123" (A07: Identification & Authentication Failures).
 * Ở production: đặt mật khẩu mới từ biến môi trường STAFF_*_PASSWORD; tài khoản nào không có mật khẩu mới mà vẫn dùng
 * mật khẩu mặc định sẽ bị vô hiệu hóa (INACTIVE).
 */
@Component
@ConditionalOnBooleanProperty(prefix = "badmintonhub.security.staff-hardening", name = "enabled", havingValue = true)
class StaffCredentialHardening implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(StaffCredentialHardening.class);
    private static final String DEFAULT_PASSWORD = "admin123";
    private static final Map<String, String> ACCOUNTS = Map.of(
            "admin", "STAFF_ADMIN_PASSWORD",
            "manager", "STAFF_MANAGER_PASSWORD",
            "cashier", "STAFF_CASHIER_PASSWORD");

    private final NamedParameterJdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    StaffCredentialHardening(final NamedParameterJdbcTemplate jdbc,
                             final PasswordEncoder passwordEncoder,
                             final Environment environment,
                             @Value("${badmintonhub.security.staff-hardening.enabled}") final boolean ignored) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    /**
     * Chạy sau Flyway nhưng trước khi web server mở cổng, nên không có lúc nào mật khẩu mặc định đăng nhập được.
     */
    @Override
    public void afterSingletonsInstantiated() {
        ACCOUNTS.forEach((username, envName) -> {
            final String newPassword = environment.getProperty(envName, "");
            final String currentHash =
                    jdbc.query("select password_hash from nhanviens where username = :u", Map.of("u", username),
                            (rs, rowNum) -> rs.getString(1)).stream().findFirst().orElse(null);
            if (currentHash == null) {
                return;
            }
            if (newPassword.length() >= 12) {
                if (!passwordEncoder.matches(newPassword, currentHash)) {
                    jdbc.update(
                            "update nhanviens set password_hash = :h, status = 'ACTIVE', updated_at = now() where username = :u",
                            Map.of("h", passwordEncoder.encode(newPassword), "u", username));
                    LOGGER.info("Staff account '{}' password rotated from {}", username, envName);
                }
            } else if (safeMatches(currentHash)) {
                jdbc.update("update nhanviens set status = 'INACTIVE', updated_at = now() where username = :u",
                        Map.of("u", username));
                LOGGER.warn("Staff account '{}' still uses the default password and was disabled. Set {} (>=12 chars).",
                        username,
                        envName);
            }
        });
    }

    private boolean safeMatches(final String hash) {
        try {
            return passwordEncoder.matches(DEFAULT_PASSWORD, hash);
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
