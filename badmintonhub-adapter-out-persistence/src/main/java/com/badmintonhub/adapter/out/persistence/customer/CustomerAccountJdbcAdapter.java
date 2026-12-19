package com.badmintonhub.adapter.out.persistence.customer;

import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.CustomerBookingQueryPort;
import com.badmintonhub.application.customer.port.out.EmailVerificationTokenRepository;
import com.badmintonhub.application.customer.result.CustomerAccountSummary;
import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.result.OccupiedSlotResult;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.taikhoan.CustomerAccount;
import com.badmintonhub.domain.taikhoan.EmailAddress;
import com.badmintonhub.domain.taikhoan.TrangThaiTaiKhoan;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Mọi câu SQL đều dùng tham số đặt tên (bind parameters) -> không có SQL Injection.
 */
@Component
class CustomerAccountJdbcAdapter implements CustomerAccountRepository, EmailVerificationTokenRepository,
        CustomerBookingQueryPort {

    private static final String ACCOUNT_COLUMNS =
            "id, khachhang_id, email, full_name, password_hash, email_verified, email_verified_at, status";

    private static final RowMapper<CustomerAccount> ACCOUNT_MAPPER = (rs, rowNum) -> CustomerAccount.restore(
            rs.getObject("id", UUID.class),
            new KhachHangId(rs.getObject("khachhang_id", UUID.class)),
            new EmailAddress(rs.getString("email")),
            rs.getString("full_name"),
            rs.getString("password_hash"),
            rs.getBoolean("email_verified"),
            toInstant(rs.getObject("email_verified_at", OffsetDateTime.class)),
            TrangThaiTaiKhoan.valueOf(rs.getString("status")));

    private static final String BOOKING_SELECT = """
            select b.id, b.lichdat_code, b.loaisan_id, s.code as loaisan_code, b.start_time, b.end_time, b.status,
                   b.deposit_amount, b.final_amount, b.cancelled_reason, b.created_at
            from lichdats b
            join loaisans s on s.id = b.loaisan_id
            """;

    private static final RowMapper<CustomerBookingResult> BOOKING_MAPPER = (rs, rowNum) -> new CustomerBookingResult(
            rs.getObject("id", UUID.class),
            rs.getString("lichdat_code"),
            rs.getObject("loaisan_id", UUID.class),
            rs.getString("loaisan_code"),
            rs.getTimestamp("start_time").toLocalDateTime(),
            rs.getTimestamp("end_time").toLocalDateTime(),
            rs.getString("status"),
            rs.getBigDecimal("deposit_amount"),
            rs.getBigDecimal("final_amount"),
            rs.getString("cancelled_reason"),
            rs.getTimestamp("created_at").toLocalDateTime(),
            null);

    private final NamedParameterJdbcTemplate jdbc;

    CustomerAccountJdbcAdapter(final NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<CustomerAccount> findByEmail(final EmailAddress email) {
        return jdbc.query("select " + ACCOUNT_COLUMNS + " from customer_accounts where lower(email) = :email",
                Map.of("email", email.value()), ACCOUNT_MAPPER).stream().findFirst();
    }

    @Override
    public Optional<CustomerAccount> findById(final UUID accountId) {
        return jdbc.query("select " + ACCOUNT_COLUMNS + " from customer_accounts where id = :id",
                Map.of("id", accountId), ACCOUNT_MAPPER).stream().findFirst();
    }

    @Override
    public void lockForBooking(final UUID accountId) {
        jdbc.queryForList("select id from customer_accounts where id = :id for update", Map.of("id", accountId));
    }

    @Override
    public boolean emailOrPhoneTaken(final EmailAddress email, final String phoneNumber) {
        final Boolean taken = jdbc.queryForObject("""
                select exists(select 1 from customer_accounts where lower(email) = :email)
                    or exists(select 1 from khachhangs where phone_number = :phone)
                """, Map.of("email", email.value(), "phone", phoneNumber), Boolean.class);
        return Boolean.TRUE.equals(taken);
    }

    @Override
    public KhachHangId createKhachHang(final String fullName, final String phoneNumber, final EmailAddress email) {
        final UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into khachhangs (id, full_name, phone_number, email, status, created_at, updated_at)
                values (:id, :name, :phone, :email, 'ACTIVE', current_timestamp, current_timestamp)
                """, Map.of("id", id, "name", fullName, "phone", phoneNumber, "email", email.value()));
        return new KhachHangId(id);
    }

    @Override
    public void insert(final CustomerAccount account) {
        jdbc.update("""
                insert into customer_accounts (id, khachhang_id, email, full_name, password_hash, email_verified, status)
                values (:id, :khachhangId, :email, :fullName, :hash, :verified, :status)
                """, new MapSqlParameterSource()
                .addValue("id", account.getId())
                .addValue("khachhangId", account.getKhachHangId().value())
                .addValue("email", account.getEmail().value())
                .addValue("fullName", account.getFullName())
                .addValue("hash", account.getPasswordHash())
                .addValue("verified", account.isEmailVerified())
                .addValue("status", account.getStatus().name()));
    }

    @Override
    public void markEmailVerified(final CustomerAccount account) {
        jdbc.update("""
                update customer_accounts set email_verified = true, email_verified_at = :at, updated_at = now()
                where id = :id
                """, new MapSqlParameterSource().addValue("id", account.getId())
                .addValue("at",
                        Timestamp.from(
                                account.getEmailVerifiedAt() == null ? Instant.now() : account.getEmailVerifiedAt())));
    }

    @Override
    public List<CustomerAccountSummary> listAccounts() {
        return jdbc.query("""
                select id, khachhang_id, email, full_name, email_verified, status, created_at
                from customer_accounts order by created_at desc limit 500
                """, Map.of(), (rs, rowNum) -> new CustomerAccountSummary(
                rs.getObject("id", UUID.class), rs.getObject("khachhang_id", UUID.class), rs.getString("email"),
                rs.getString("full_name"), rs.getBoolean("email_verified"), rs.getString("status"),
                toInstant(rs.getObject("created_at", OffsetDateTime.class))));
    }

    @Override
    public void save(final UUID accountId, final String tokenHash, final Instant expiresAt) {
        jdbc.update("""
                insert into email_verification_tokens (id, account_id, token_hash, expires_at)
                values (:id, :accountId, :hash, :expiresAt)
                """, new MapSqlParameterSource().addValue("id", UUID.randomUUID()).addValue("accountId", accountId)
                .addValue("hash", tokenHash).addValue("expiresAt", Timestamp.from(expiresAt)));
    }

    @Override
    public Optional<UUID> consume(final String tokenHash, final Instant now) {
        return jdbc.query("""
                        update email_verification_tokens set used_at = :now
                        where token_hash = :hash and used_at is null and expires_at > :now
                        returning account_id
                        """, new MapSqlParameterSource().addValue("hash", tokenHash).addValue("now", Timestamp.from(now)),
                (rs, rowNum) -> rs.getObject("account_id", UUID.class)).stream().findFirst();
    }

    @Override
    public void invalidateAll(final UUID accountId, final Instant now) {
        jdbc.update(
                "update email_verification_tokens set used_at = :now where account_id = :accountId and used_at is null",
                new MapSqlParameterSource().addValue("accountId", accountId).addValue("now", Timestamp.from(now)));
    }

    @Override
    public List<CustomerBookingResult> listByKhachHang(final KhachHangId khachhangId) {
        return jdbc.query(BOOKING_SELECT + " where b.khachhang_id = :khachhangId order by b.start_time desc limit 200",
                Map.of("khachhangId", khachhangId.value()), BOOKING_MAPPER);
    }

    @Override
    public Optional<CustomerBookingResult> findOwned(final KhachHangId khachhangId, final UUID lichdatId) {
        return jdbc.query(BOOKING_SELECT + " where b.id = :id and b.khachhang_id = :khachhangId",
                Map.of("id", lichdatId, "khachhangId", khachhangId.value()), BOOKING_MAPPER).stream().findFirst();
    }

    @Override
    public List<OccupiedSlotResult> occupiedSlots(final LocalDate date) {
        return jdbc.query("""
                        select loaisan_id, start_time, end_time from lichdats
                        where status in ('CHO_COC', 'DA_COC', 'DANG_CHOI')
                          and start_time < :dayEnd and end_time > :dayStart
                        order by start_time
                        """, new MapSqlParameterSource()
                        .addValue("dayStart", Timestamp.valueOf(date.atStartOfDay()))
                        .addValue("dayEnd", Timestamp.valueOf(date.plusDays(1).atStartOfDay())),
                (rs, rowNum) -> new OccupiedSlotResult(rs.getObject("loaisan_id", UUID.class),
                        rs.getTimestamp("start_time").toLocalDateTime(),
                        rs.getTimestamp("end_time").toLocalDateTime()));
    }

    private static Instant toInstant(final OffsetDateTime value) {
        return value == null ? null : value.toInstant();
    }
}
