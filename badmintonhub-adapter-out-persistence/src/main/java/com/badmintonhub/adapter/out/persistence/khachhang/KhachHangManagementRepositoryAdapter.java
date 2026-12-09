package com.badmintonhub.adapter.out.persistence.khachhang;

import com.badmintonhub.application.khachhang.port.out.KhachHangManagementRepository;
import com.badmintonhub.application.khachhang.result.KhachHangResult;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class KhachHangManagementRepositoryAdapter implements KhachHangManagementRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    KhachHangManagementRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<KhachHangResult> listKhachHangs(final String keyword) {
        final String like = keyword == null || keyword.isBlank() ? "%" : "%" + keyword.trim().toLowerCase() + "%";
        return jdbcTemplate.query("""
                        select c.id, c.full_name, c.phone_number, c.email, c.status, c.blacklist_reason, c.created_at,
                               count(b.id) as total_lichdats
                        from khachhangs c
                        left join lichdats b on b.khachhang_id = c.id
                        where lower(c.full_name) like :keyword
                           or lower(c.phone_number) like :keyword
                           or lower(coalesce(c.email, '')) like :keyword
                        group by c.id, c.full_name, c.phone_number, c.email, c.status, c.blacklist_reason, c.created_at
                        order by c.created_at desc, c.full_name
                        """,
                Map.of("keyword", like),
                (rs, rowNum) -> new KhachHangResult(rs.getObject("id", UUID.class),
                        rs.getString("full_name"),
                        rs.getString("phone_number"),
                        rs.getString("email"),
                        rs.getString("status"),
                        rs.getString("blacklist_reason"),
                        rs.getLong("total_lichdats"),
                        rs.getTimestamp("created_at").toLocalDateTime()));
    }

    @Override
    public Optional<KhachHangResult> findByPhone(final String phoneNumber) {
        return listKhachHangs(phoneNumber).stream()
                .filter(khachhang -> khachhang.phoneNumber().equals(phoneNumber))
                .findFirst();
    }

    @Override
    public KhachHangResult createKhachHang(final String fullName,
                                           final String phoneNumber,
                                           final String email,
                                           final String status) {
        final UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                        insert into khachhangs (id, full_name, phone_number, email, status)
                        values (:id, :fullName, :phoneNumber, :email, :status)
                        """,
                new MapSqlParameterSource().addValue("id", id)
                        .addValue("fullName", fullName)
                        .addValue("phoneNumber", phoneNumber)
                        .addValue("email", email)
                        .addValue("status", status));
        return findByPhone(phoneNumber).orElseThrow();
    }

    @Override
    public KhachHangResult updateKhachHang(final UUID khachhangId,
                                           final String fullName,
                                           final String phoneNumber,
                                           final String email,
                                           final String status) {
        jdbcTemplate.update("""
                        update khachhangs
                        set full_name = :fullName,
                            phone_number = :phoneNumber,
                            email = :email,
                            status = :status,
                            updated_at = current_timestamp
                        where id = :id
                        """,
                new MapSqlParameterSource().addValue("id", khachhangId)
                        .addValue("fullName", fullName)
                        .addValue("phoneNumber", phoneNumber)
                        .addValue("email", email)
                        .addValue("status", status));
        return findByPhone(phoneNumber).orElseThrow();
    }

    @Override
    public KhachHangResult updateKhachHangStatus(final UUID khachhangId, final String status) {
        jdbcTemplate.update("""
                update khachhangs
                set status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", khachhangId, "status", status));
        return findKhachHangById(khachhangId);
    }

    @Override
    public KhachHangResult blacklistKhachHang(final UUID khachhangId, final String reason) {
        jdbcTemplate.update("""
                update khachhangs
                set status = 'BLACKLIST',
                    blacklist_reason = :reason,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", khachhangId, "reason", reason));
        return findKhachHangById(khachhangId);
    }

    @Override
    public KhachHangResult activateKhachHang(final UUID khachhangId) {
        jdbcTemplate.update("""
                update khachhangs
                set status = 'ACTIVE',
                    blacklist_reason = null,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", khachhangId));
        return findKhachHangById(khachhangId);
    }

    private KhachHangResult findKhachHangById(final UUID khachhangId) {
        return jdbcTemplate.query("""
                        select c.id, c.full_name, c.phone_number, c.email, c.status, c.blacklist_reason, c.created_at,
                               count(b.id) as total_lichdats
                        from khachhangs c
                        left join lichdats b on b.khachhang_id = c.id
                        where c.id = :id
                        group by c.id, c.full_name, c.phone_number, c.email, c.status, c.blacklist_reason, c.created_at
                        """,
                Map.of("id", khachhangId),
                (rs, rowNum) -> new KhachHangResult(rs.getObject("id", UUID.class),
                        rs.getString("full_name"),
                        rs.getString("phone_number"),
                        rs.getString("email"),
                        rs.getString("status"),
                        rs.getString("blacklist_reason"),
                        rs.getLong("total_lichdats"),
                        rs.getTimestamp("created_at").toLocalDateTime())).stream().findFirst().orElseThrow();
    }
}
