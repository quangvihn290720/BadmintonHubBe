package com.badmintonhub.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Component
@org.springframework.core.annotation.Order(100)
@ConditionalOnBooleanProperty(prefix = "badmintonhub.seed", name = "enabled", havingValue = true)
class DevSeedDataRunner implements ApplicationRunner {

    private static final String PASSWORD_HASH = "$2a$10$dDbEUaWK0E4E7xeTNuOKueql9Kuj4WpdV1smbE3r78w/ioDqjGKEG";

    private final JdbcTemplate jdbcTemplate;

    DevSeedDataRunner(final JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(final ApplicationArguments args) {
        seedNhanVien("11111111-1111-1111-1111-111111111111", "System Admin", "admin", "ADMIN");
        seedNhanVien("11111111-1111-1111-1111-111111111112", "Demo Manager", "manager", "QUAN_LY");
        seedNhanVien("11111111-1111-1111-1111-111111111113", "Demo Cashier", "cashier", "THU_NGAN");
        seedLoaiSan("22222222-2222-2222-2222-222222222221",
                "COURT-01",
                BigDecimal.valueOf(90000),
                "Zone A - front left",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222222",
                "COURT-02",
                BigDecimal.valueOf(90000),
                "Zone A - front right",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222223",
                "COURT-03",
                BigDecimal.valueOf(100000),
                "Zone A - middle left",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222224",
                "COURT-04",
                BigDecimal.valueOf(100000),
                "Zone A - middle right",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222225",
                "COURT-05",
                BigDecimal.valueOf(110000),
                "Zone B - back left",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222226",
                "COURT-06",
                BigDecimal.valueOf(110000),
                "Zone B - back right",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222227",
                "COURT-07",
                BigDecimal.valueOf(160000),
                "VIP zone - premium mat",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222228",
                "COURT-08",
                BigDecimal.valueOf(160000),
                "VIP zone - camera view",
                "SAN_SONG");
        seedLoaiSan("22222222-2222-2222-2222-222222222229",
                "COURT-09",
                BigDecimal.valueOf(120000),
                "Zone C - maintenance scheduled",
                "BAO_TRI_LUOI");
        seedLoaiSan("22222222-2222-2222-2222-222222222230",
                "COURT-10",
                BigDecimal.valueOf(120000),
                "Zone C - maintenance demo loaisan",
                "BAO_TRI_LUOI");
        seedKhachHang("33333333-3333-3333-3333-333333333331",
                "Nguyen Van An",
                "0901234567",
                "an.nguyen@example.com",
                "ACTIVE");
        seedKhachHang("33333333-3333-3333-3333-333333333332",
                "Tran Thi Binh",
                "0912345678",
                "binh.tran@example.com",
                "ACTIVE");
        seedKhachHang("33333333-3333-3333-3333-333333333333",
                "Demo Blacklist",
                "0999999999",
                "blacklist@example.com",
                "BLACKLIST");
        seedKhungGio("44444444-4444-4444-4444-444444444441",
                "Standard Morning",
                LocalTime.of(6, 0),
                LocalTime.of(16, 0),
                BigDecimal.valueOf(1.00));
        seedKhungGio("44444444-4444-4444-4444-444444444442",
                "Standard Evening Peak",
                LocalTime.of(16, 0),
                LocalTime.of(22, 0),
                BigDecimal.valueOf(1.50));
        seedKhungGio("44444444-4444-4444-4444-444444444443",
                "VIP All Day",
                LocalTime.of(6, 0),
                LocalTime.of(22, 0),
                BigDecimal.valueOf(1.00));
        seedDichVu("55555555-5555-5555-5555-555555555551", "Water", "NUOC", BigDecimal.valueOf(10000), 100);
        seedDichVu("55555555-5555-5555-5555-555555555552", "Sports Drink", "NUOC", BigDecimal.valueOf(15000), 80);
        seedDichVu("55555555-5555-5555-5555-555555555553", "Racket Rental", "THUE_VOT", BigDecimal.valueOf(30000), 20);
        seedDichVu("55555555-5555-5555-5555-555555555554",
                "Shuttlecock Tube",
                "BAN_CAU",
                BigDecimal.valueOf(120000),
                30);
        seedDichVu("55555555-5555-5555-5555-555555555555", "String Repair", "DAN_LUOI", BigDecimal.valueOf(80000), 15);
        seedKhuyenMai("66666666-6666-6666-6666-666666666661",
                "DEV10",
                "PERCENT",
                BigDecimal.TEN,
                50,
                LocalDateTime.now().plusDays(30),
                "ACTIVE");
        seedKhuyenMai("66666666-6666-6666-6666-666666666662",
                "EXPIRED10",
                "PERCENT",
                BigDecimal.TEN,
                50,
                LocalDateTime.now().minusDays(1),
                "ACTIVE");
        seedKhuyenMai("66666666-6666-6666-6666-666666666663",
                "INACTIVE10",
                "PERCENT",
                BigDecimal.TEN,
                50,
                LocalDateTime.now().plusDays(30),
                "INACTIVE");
    }

    private void seedNhanVien(final String id, final String fullName, final String username, final String role) {
        jdbcTemplate.update("""
                insert into nhanviens (id, full_name, username, password_hash, role, status)
                values (?, ?, ?, ?, ?, 'ACTIVE')
                on conflict (id) do update
                set full_name = excluded.full_name,
                    username = excluded.username,
                    password_hash = excluded.password_hash,
                    role = excluded.role,
                    status = excluded.status
                """, UUID.fromString(id), fullName, username, PASSWORD_HASH, role);
    }

    private void seedLoaiSan(final String id, final String code, final BigDecimal price, final String note,
                             final String status) {
        jdbcTemplate.update("""
                insert into loaisans (id, code, base_price_per_hour, location_note, status)
                values (?, ?, ?, ?, ?)
                on conflict (id) do update
                set code = excluded.code,
                    base_price_per_hour = excluded.base_price_per_hour,
                    location_note = excluded.location_note,
                    status = excluded.status
                """, UUID.fromString(id), code, price, note, status);
    }

    private void seedKhachHang(final String id, final String fullName, final String phone, final String email,
                               final String status) {
        jdbcTemplate.update("""
                insert into khachhangs (id, full_name, phone_number, email, status)
                values (?, ?, ?, ?, ?)
                on conflict (id) do update
                set full_name = excluded.full_name,
                    phone_number = excluded.phone_number,
                    email = excluded.email,
                    status = excluded.status
                """, UUID.fromString(id), fullName, phone, email, status);
    }

    private void seedKhungGio(final String id, final String name, final LocalTime startTime, final LocalTime endTime,
                              final BigDecimal multiplier) {
        jdbcTemplate.update("""
                insert into khung_gio (id, name, start_time, end_time, multiplier, effective_from, status)
                values (?, ?, ?, ?, ?, ?, 'ACTIVE')
                on conflict (id) do update
                set name = excluded.name,
                    start_time = excluded.start_time,
                    end_time = excluded.end_time,
                    multiplier = excluded.multiplier,
                    effective_from = excluded.effective_from,
                    status = excluded.status
                """, UUID.fromString(id), name, startTime, endTime, multiplier, LocalDate.now());
    }

    private void seedDichVu(final String id,
                            final String name,
                            final String type,
                            final BigDecimal price,
                            final int stock) {
        jdbcTemplate.update("""
                insert into dich_vu (id, name, type, price, stock_quantity, status)
                values (?, ?, ?, ?, ?, 'ACTIVE')
                on conflict (id) do update
                set name = excluded.name,
                    type = excluded.type,
                    price = excluded.price,
                    stock_quantity = excluded.stock_quantity,
                    status = excluded.status
                """, UUID.fromString(id), name, type, price, stock);
    }

    private void seedKhuyenMai(final String id, final String code, final String type, final BigDecimal value,
                               final int quantity, final LocalDateTime expiredAt, final String status) {
        jdbcTemplate.update("""
                insert into khuyenmais (id, code, discount_type, discount_value, remaining_quantity, expired_at, status)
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


