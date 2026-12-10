package com.badmintonhub.adapter.out.persistence.admin;

import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.admin.result.AdminKhuyenMaiResult;
import com.badmintonhub.application.admin.result.AdminDichVuResult;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class AdminManagementRepositoryAdapter implements AdminManagementRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    AdminManagementRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean loaisanCodeExists(final String code, final UUID excludedId) {
        if (excludedId == null) {
            return exists("select count(*) from loaisans where code = :code", Map.of("code", code));
        }
        return exists("""
                select count(*) from loaisans
                where code = :code
                  and id <> :excludedId
                """, Map.of("code", code, "excludedId", excludedId));
    }

    @Override
    public AdminLoaiSanResult insertLoaiSan(final UUID id,
                                            final String code,
                                            final BigDecimal basePricePerHour,
                                            final String locationNote,
                                            final String status) {
        jdbcTemplate.update("""
                        insert into loaisans(id, code, base_price_per_hour, location_note, status)
                        values (:id, :code, :price, :locationNote, :status)
                        """,
                Map.of("id",
                        id,
                        "code",
                        code,
                        "price",
                        basePricePerHour,
                        "locationNote",
                        nullable(locationNote),
                        "status",
                        status));
        return findLoaiSan(id).orElseThrow();
    }

    @Override
    public Optional<AdminLoaiSanResult> updateLoaiSan(final UUID id,
                                                      final String code,
                                                      final BigDecimal basePricePerHour,
                                                      final String locationNote,
                                                      final String status) {
        jdbcTemplate.update("""
                        update loaisans
                        set code = :code,
                            base_price_per_hour = :price,
                            location_note = :locationNote,
                            status = :status,
                            updated_at = current_timestamp
                        where id = :id
                        """,
                Map.of("id",
                        id,
                        "code",
                        code,
                        "price",
                        basePricePerHour,
                        "locationNote",
                        nullable(locationNote),
                        "status",
                        status));
        return findLoaiSan(id);
    }

    @Override
    public Optional<AdminLoaiSanResult> updateTrangThaiVanHanh(final UUID id, final String status) {
        jdbcTemplate.update("""
                update loaisans set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findLoaiSan(id);
    }

    @Override
    public List<AdminLoaiSanResult> listLoaiSans() {
        return jdbcTemplate.query("""
                        select id, code, base_price_per_hour, location_note, status
                        from loaisans order by code
                        """,
                Map.of(),
                (rs, rowNum) -> new AdminLoaiSanResult(rs.getObject("id", UUID.class),
                        rs.getString("code"),
                        rs.getBigDecimal("base_price_per_hour"),
                        rs.getString("location_note"),
                        rs.getString("status")));
    }

    @Override
    public AdminDichVuResult insertDichVu(final UUID id,
                                          final String name,
                                          final String type,
                                          final BigDecimal price,
                                          final int stockQuantity,
                                          final String status) {
        jdbcTemplate.update("""
                        insert into dich_vu(id, name, type, price, stock_quantity, status)
                        values (:id, :name, :type, :price, :stock, :status)
                        """,
                Map.of("id", id, "name", name, "type", type, "price", price, "stock", stockQuantity, "status", status));
        return findDichVu(id).orElseThrow();
    }

    @Override
    public Optional<AdminDichVuResult> updateDichVu(final UUID id,
                                                    final String name,
                                                    final String type,
                                                    final BigDecimal price,
                                                    final int stockQuantity,
                                                    final String status) {
        jdbcTemplate.update("""
                        update dich_vu
                        set name = :name,
                            type = :type,
                            price = :price,
                            stock_quantity = :stock,
                            status = :status,
                            updated_at = current_timestamp
                        where id = :id
                        """,
                Map.of("id", id, "name", name, "type", type, "price", price, "stock", stockQuantity, "status", status));
        return findDichVu(id);
    }

    @Override
    public Optional<AdminDichVuResult> adjustDichVuStock(final UUID id, final int adjustment) {
        final int updated = jdbcTemplate.update("""
                update dich_vu
                set stock_quantity = stock_quantity + :adjustment,
                    updated_at = current_timestamp
                where id = :id
                  and stock_quantity + :adjustment >= 0
                """, Map.of("id", id, "adjustment", adjustment));
        return updated == 0 ? Optional.empty() : findDichVu(id);
    }

    @Override
    public Optional<AdminDichVuResult> updateTrangThaiDichVu(final UUID id, final String status) {
        jdbcTemplate.update("""
                update dich_vu set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findDichVu(id);
    }

    @Override
    public List<AdminDichVuResult> listDichVus() {
        return jdbcTemplate.query("""
                        select id, name, type, price, stock_quantity, status
                        from dich_vu order by type, name
                        """,
                Map.of(),
                (rs, rowNum) -> new AdminDichVuResult(rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock_quantity"),
                        rs.getString("status")));
    }

    @Override
    public boolean khuyenmaiCodeExists(final String code, final UUID excludedId) {
        if (excludedId == null) {
            return exists("select count(*) from khuyenmais where code = :code", Map.of("code", code));
        }
        return exists("""
                select count(*) from khuyenmais
                where code = :code
                  and id <> :excludedId
                """, Map.of("code", code, "excludedId", excludedId));
    }

    @Override
    public AdminKhuyenMaiResult insertKhuyenMai(final UUID id,
                                                final String code,
                                                final String loaiGiamGia,
                                                final BigDecimal discountValue,
                                                final int remainingQuantity,
                                                final LocalDateTime expiredAt,
                                                final String status) {
        jdbcTemplate.update("""
                        insert into khuyenmais(id, code, discount_type, discount_value, remaining_quantity, expired_at, status)
                        values (:id, :code, :type, :value, :quantity, :expiredAt, :status)
                        """,
                Map.of("id",
                        id,
                        "code",
                        code,
                        "type",
                        loaiGiamGia,
                        "value",
                        discountValue,
                        "quantity",
                        remainingQuantity,
                        "expiredAt",
                        expiredAt,
                        "status",
                        status));
        return findKhuyenMai(id).orElseThrow();
    }

    @Override
    public Optional<AdminKhuyenMaiResult> updateKhuyenMai(final UUID id,
                                                          final String code,
                                                          final String loaiGiamGia,
                                                          final BigDecimal discountValue,
                                                          final int remainingQuantity,
                                                          final LocalDateTime expiredAt,
                                                          final String status) {
        jdbcTemplate.update("""
                        update khuyenmais
                        set code = :code,
                            discount_type = :type,
                            discount_value = :value,
                            remaining_quantity = :quantity,
                            expired_at = :expiredAt,
                            status = :status,
                            updated_at = current_timestamp
                        where id = :id
                        """,
                Map.of("id",
                        id,
                        "code",
                        code,
                        "type",
                        loaiGiamGia,
                        "value",
                        discountValue,
                        "quantity",
                        remainingQuantity,
                        "expiredAt",
                        expiredAt,
                        "status",
                        status));
        return findKhuyenMai(id);
    }

    @Override
    public Optional<AdminKhuyenMaiResult> updateTrangThaiKhuyenMai(final UUID id, final String status) {
        jdbcTemplate.update("""
                update khuyenmais set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findKhuyenMai(id);
    }

    @Override
    public List<AdminKhuyenMaiResult> listKhuyenMais() {
        return jdbcTemplate.query("""
                        select id, code, discount_type, discount_value, remaining_quantity, expired_at, status
                        from khuyenmais order by code
                        """,
                Map.of(),
                (rs, rowNum) -> new AdminKhuyenMaiResult(rs.getObject("id", UUID.class),
                        rs.getString("code"),
                        rs.getString("discount_type"),
                        rs.getBigDecimal("discount_value"),
                        rs.getInt("remaining_quantity"),
                        rs.getTimestamp("expired_at").toLocalDateTime(),
                        rs.getString("status")));
    }

    @Override
    public boolean usernameExists(final String username) {
        return exists("select count(*) from nhanviens where username = :username", Map.of("username", username));
    }

    @Override
    public AdminNhanVienResult insertNhanVien(final UUID id,
                                              final String fullName,
                                              final String username,
                                              final String passwordHash,
                                              final String role,
                                              final String status) {
        jdbcTemplate.update("""
                        insert into nhanviens(id, full_name, username, password_hash, role, status)
                        values (:id, :fullName, :username, :passwordHash, :role, :status)
                        """,
                Map.of("id",
                        id,
                        "fullName",
                        fullName,
                        "username",
                        username,
                        "passwordHash",
                        passwordHash,
                        "role",
                        role,
                        "status",
                        status));
        return findNhanVien(id).orElseThrow();
    }

    @Override
    public List<UUID> lockActiveAdminIds() {
        return jdbcTemplate.query("""
                        select id from nhanviens
                        where role = 'ADMIN' and status = 'ACTIVE'
                        order by id
                        for update
                        """,
                Map.of(),
                (rs, rowNum) -> rs.getObject("id", UUID.class));
    }

    @Override
    public Optional<AdminNhanVienResult> updateTrangThaiNhanVien(final UUID id, final String status) {
        jdbcTemplate.update("""
                update nhanviens set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findNhanVien(id);
    }

    @Override
    public Optional<AdminNhanVienResult> updateNhanVienVaiTro(final UUID id, final String role) {
        jdbcTemplate.update("""
                update nhanviens set role = :role, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "role", role));
        return findNhanVien(id);
    }

    @Override
    public List<AdminNhanVienResult> listNhanViens() {
        return jdbcTemplate.query("""
                        select id, full_name, username, role, status
                        from nhanviens order by username
                        """,
                Map.of(),
                (rs, rowNum) -> new AdminNhanVienResult(rs.getObject("id", UUID.class),
                        rs.getString("full_name"),
                        rs.getString("username"),
                        rs.getString("role"),
                        rs.getString("status")));
    }

    private Optional<AdminLoaiSanResult> findLoaiSan(final UUID id) {
        return listOne("""
                        select id, code, base_price_per_hour, location_note, status from loaisans where id = :id
                        """,
                Map.of("id", id),
                (rs, rowNum) -> new AdminLoaiSanResult(rs.getObject("id", UUID.class),
                        rs.getString("code"),
                        rs.getBigDecimal("base_price_per_hour"),
                        rs.getString("location_note"),
                        rs.getString("status")));
    }

    private Optional<AdminDichVuResult> findDichVu(final UUID id) {
        return listOne("""
                        select id, name, type, price, stock_quantity, status from dich_vu where id = :id
                        """,
                Map.of("id", id),
                (rs, rowNum) -> new AdminDichVuResult(rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock_quantity"),
                        rs.getString("status")));
    }

    private Optional<AdminKhuyenMaiResult> findKhuyenMai(final UUID id) {
        return listOne("""
                        select id, code, discount_type, discount_value, remaining_quantity, expired_at, status
                        from khuyenmais where id = :id
                        """,
                Map.of("id", id),
                (rs, rowNum) -> new AdminKhuyenMaiResult(rs.getObject("id", UUID.class),
                        rs.getString("code"),
                        rs.getString("discount_type"),
                        rs.getBigDecimal("discount_value"),
                        rs.getInt("remaining_quantity"),
                        rs.getTimestamp("expired_at").toLocalDateTime(),
                        rs.getString("status")));
    }

    @Override
    public Optional<AdminNhanVienResult> findNhanVien(final UUID id) {
        return listOne("""
                        select id, full_name, username, role, status from nhanviens where id = :id
                        """,
                Map.of("id", id),
                (rs, rowNum) -> new AdminNhanVienResult(rs.getObject("id", UUID.class),
                        rs.getString("full_name"),
                        rs.getString("username"),
                        rs.getString("role"),
                        rs.getString("status")));
    }

    private boolean exists(final String sql, final Map<String, Object> parameters) {
        final Integer count = jdbcTemplate.queryForObject(sql, parameters, Integer.class);
        return count != null && count > 0;
    }

    private <T> Optional<T> listOne(final String sql,
                                    final Map<String, Object> parameters,
                                    final org.springframework.jdbc.core.RowMapper<T> mapper) {
        return jdbcTemplate.query(sql, parameters, mapper).stream().findFirst();
    }

    private String nullable(final String value) {
        return value == null || value.isBlank() ? "" : value;
    }
}


