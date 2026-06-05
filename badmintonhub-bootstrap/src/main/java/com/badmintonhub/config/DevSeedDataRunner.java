package com.badmintonhub.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@Profile("dev")
@ConditionalOnBooleanProperty(prefix = "badmintonhub.seed", name = "enabled", havingValue = true)
class DevSeedDataRunner implements ApplicationRunner {

    private static final String PASSWORD_HASH = "$2a$10$dDbEUaWK0E4E7xeTNuOKueql9Kuj4WpdV1smbE3r78w/ioDqjGKEG";

    private final JdbcTemplate jdbcTemplate;

    DevSeedDataRunner(final JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(final ApplicationArguments args) {
        seedEmployee("11111111-1111-1111-1111-111111111111", "System Admin", "admin", "ADMIN");
        seedEmployee("11111111-1111-1111-1111-111111111112", "Demo Manager", "manager", "MANAGER");
        seedEmployee("11111111-1111-1111-1111-111111111113", "Demo Cashier", "cashier", "CASHIER");
        seedCourt("22222222-2222-2222-2222-222222222221", "A01", "Front court");
        seedCourt("22222222-2222-2222-2222-222222222222", "A02", "Middle court");
        seedCourt("22222222-2222-2222-2222-222222222223", "A03", "Back court");
        seedServiceItem("55555555-5555-5555-5555-555555555551", "Water", "DRINK", BigDecimal.valueOf(10000), 100);
        seedServiceItem("55555555-5555-5555-5555-555555555552", "Sports Drink", "DRINK", BigDecimal.valueOf(15000), 80);
        seedServiceItem("55555555-5555-5555-5555-555555555553", "Racket Rental", "RACKET_RENTAL", BigDecimal.valueOf(30000), 20);
        seedPromotion("66666666-6666-6666-6666-666666666661", "DEV10", "PERCENTAGE", BigDecimal.TEN, 50, LocalDateTime.now().plusDays(30), "ACTIVE");
        seedPromotion("66666666-6666-6666-6666-666666666662", "EXPIRED10", "PERCENTAGE", BigDecimal.TEN, 50, LocalDateTime.now().minusDays(1), "ACTIVE");
        seedPromotion("66666666-6666-6666-6666-666666666663", "INACTIVE10", "PERCENTAGE", BigDecimal.TEN, 50, LocalDateTime.now().plusDays(30), "INACTIVE");
    }

    private void seedEmployee(final String id, final String fullName, final String username, final String role) {
        jdbcTemplate.update("""
                insert into employees (id, full_name, username, password_hash, role, status)
                values (?, ?, ?, ?, ?, 'ACTIVE')
                on conflict (id) do update
                set full_name = excluded.full_name,
                    username = excluded.username,
                    password_hash = excluded.password_hash,
                    role = excluded.role,
                    status = excluded.status
                """, UUID.fromString(id), fullName, username, PASSWORD_HASH, role);
    }

    private void seedCourt(final String id, final String code, final String note) {
        jdbcTemplate.update("""
                insert into courts (id, code, base_price_per_hour, location_note, status)
                values (?, ?, 100000.00, ?, 'AVAILABLE')
                on conflict (id) do update
                set code = excluded.code,
                    base_price_per_hour = excluded.base_price_per_hour,
                    location_note = excluded.location_note,
                    status = excluded.status
                """, UUID.fromString(id), code, note);
    }

    private void seedServiceItem(final String id, final String name, final String type, final BigDecimal price, final int stock) {
        jdbcTemplate.update("""
                insert into service_items (id, name, type, price, stock_quantity, status)
                values (?, ?, ?, ?, ?, 'ACTIVE')
                on conflict (id) do update
                set name = excluded.name,
                    type = excluded.type,
                    price = excluded.price,
                    stock_quantity = excluded.stock_quantity,
                    status = excluded.status
                """, UUID.fromString(id), name, type, price, stock);
    }

    private void seedPromotion(final String id, final String code, final String type, final BigDecimal value,
                               final int quantity, final LocalDateTime expiredAt, final String status) {
        jdbcTemplate.update("""
                insert into promotions (id, code, discount_type, discount_value, remaining_quantity, expired_at, status)
                values (?, ?, ?, ?, ?, ?, ?)
                on conflict (id) do update
                set code = excluded.code,
                    discount_type = excluded.discount_type,
                    discount_value = excluded.discount_value,
                    remaining_quantity = excluded.remaining_quantity,
                    expired_at = excluded.expired_at,
                    status = excluded.status
                """, UUID.fromString(id), code, type, value, quantity, expiredAt, status);
    }
}
