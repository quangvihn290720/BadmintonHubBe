package com.badmintonhub.adapter.out.persistence.admin;

import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.admin.result.AdminPromotionResult;
import com.badmintonhub.application.admin.result.AdminServiceItemResult;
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
    public boolean courtCodeExists(final String code, final UUID excludedId) {
        if (excludedId == null) {
            return exists("select count(*) from courts where code = :code", Map.of("code", code));
        }
        return exists("""
                select count(*) from courts
                where code = :code
                  and id <> :excludedId
                """, Map.of("code", code, "excludedId", excludedId));
    }

    @Override
    public AdminCourtResult insertCourt(final UUID id, final String code, final BigDecimal basePricePerHour,
                                        final String locationNote, final String status) {
        jdbcTemplate.update("""
                insert into courts(id, code, base_price_per_hour, location_note, status)
                values (:id, :code, :price, :locationNote, :status)
                """, Map.of("id", id, "code", code, "price", basePricePerHour,
                "locationNote", nullable(locationNote), "status", status));
        return findCourt(id).orElseThrow();
    }

    @Override
    public Optional<AdminCourtResult> updateCourt(final UUID id, final String code, final BigDecimal basePricePerHour,
                                                  final String locationNote, final String status) {
        jdbcTemplate.update("""
                update courts
                set code = :code,
                    base_price_per_hour = :price,
                    location_note = :locationNote,
                    status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", id, "code", code, "price", basePricePerHour,
                "locationNote", nullable(locationNote), "status", status));
        return findCourt(id);
    }

    @Override
    public Optional<AdminCourtResult> updateCourtStatus(final UUID id, final String status) {
        jdbcTemplate.update("""
                update courts set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findCourt(id);
    }

    @Override
    public List<AdminCourtResult> listCourts() {
        return jdbcTemplate.query("""
                select id, code, base_price_per_hour, location_note, status
                from courts order by code
                """, Map.of(), (rs, rowNum) -> new AdminCourtResult(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getBigDecimal("base_price_per_hour"),
                rs.getString("location_note"),
                rs.getString("status")
        ));
    }

    @Override
    public AdminServiceItemResult insertServiceItem(final UUID id, final String name, final String type,
                                                    final BigDecimal price, final int stockQuantity,
                                                    final String status) {
        jdbcTemplate.update("""
                insert into service_items(id, name, type, price, stock_quantity, status)
                values (:id, :name, :type, :price, :stock, :status)
                """, Map.of("id", id, "name", name, "type", type, "price", price,
                "stock", stockQuantity, "status", status));
        return findServiceItem(id).orElseThrow();
    }

    @Override
    public Optional<AdminServiceItemResult> updateServiceItem(final UUID id, final String name, final String type,
                                                              final BigDecimal price, final int stockQuantity,
                                                              final String status) {
        jdbcTemplate.update("""
                update service_items
                set name = :name,
                    type = :type,
                    price = :price,
                    stock_quantity = :stock,
                    status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", id, "name", name, "type", type, "price", price,
                "stock", stockQuantity, "status", status));
        return findServiceItem(id);
    }

    @Override
    public Optional<AdminServiceItemResult> adjustServiceItemStock(final UUID id, final int adjustment) {
        final int updated = jdbcTemplate.update("""
                update service_items
                set stock_quantity = stock_quantity + :adjustment,
                    updated_at = current_timestamp
                where id = :id
                  and stock_quantity + :adjustment >= 0
                """, Map.of("id", id, "adjustment", adjustment));
        return updated == 0 ? Optional.empty() : findServiceItem(id);
    }

    @Override
    public Optional<AdminServiceItemResult> updateServiceItemStatus(final UUID id, final String status) {
        jdbcTemplate.update("""
                update service_items set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findServiceItem(id);
    }

    @Override
    public List<AdminServiceItemResult> listServiceItems() {
        return jdbcTemplate.query("""
                select id, name, type, price, stock_quantity, status
                from service_items order by type, name
                """, Map.of(), (rs, rowNum) -> new AdminServiceItemResult(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("type"),
                rs.getBigDecimal("price"),
                rs.getInt("stock_quantity"),
                rs.getString("status")
        ));
    }

    @Override
    public boolean promotionCodeExists(final String code, final UUID excludedId) {
        if (excludedId == null) {
            return exists("select count(*) from promotions where code = :code", Map.of("code", code));
        }
        return exists("""
                select count(*) from promotions
                where code = :code
                  and id <> :excludedId
                """, Map.of("code", code, "excludedId", excludedId));
    }

    @Override
    public AdminPromotionResult insertPromotion(final UUID id, final String code, final String discountType,
                                                final BigDecimal discountValue, final int remainingQuantity,
                                                final LocalDateTime expiredAt, final String status) {
        jdbcTemplate.update("""
                insert into promotions(id, code, discount_type, discount_value, remaining_quantity, expired_at, status)
                values (:id, :code, :type, :value, :quantity, :expiredAt, :status)
                """, Map.of("id", id, "code", code, "type", discountType, "value", discountValue,
                "quantity", remainingQuantity, "expiredAt", expiredAt, "status", status));
        return findPromotion(id).orElseThrow();
    }

    @Override
    public Optional<AdminPromotionResult> updatePromotion(final UUID id, final String code, final String discountType,
                                                          final BigDecimal discountValue, final int remainingQuantity,
                                                          final LocalDateTime expiredAt, final String status) {
        jdbcTemplate.update("""
                update promotions
                set code = :code,
                    discount_type = :type,
                    discount_value = :value,
                    remaining_quantity = :quantity,
                    expired_at = :expiredAt,
                    status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", id, "code", code, "type", discountType, "value", discountValue,
                "quantity", remainingQuantity, "expiredAt", expiredAt, "status", status));
        return findPromotion(id);
    }

    @Override
    public Optional<AdminPromotionResult> updatePromotionStatus(final UUID id, final String status) {
        jdbcTemplate.update("""
                update promotions set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findPromotion(id);
    }

    @Override
    public List<AdminPromotionResult> listPromotions() {
        return jdbcTemplate.query("""
                select id, code, discount_type, discount_value, remaining_quantity, expired_at, status
                from promotions order by code
                """, Map.of(), (rs, rowNum) -> new AdminPromotionResult(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getString("discount_type"),
                rs.getBigDecimal("discount_value"),
                rs.getInt("remaining_quantity"),
                rs.getTimestamp("expired_at").toLocalDateTime(),
                rs.getString("status")
        ));
    }

    @Override
    public boolean usernameExists(final String username) {
        return exists("select count(*) from employees where username = :username", Map.of("username", username));
    }

    @Override
    public AdminEmployeeResult insertEmployee(final UUID id, final String fullName, final String username,
                                              final String passwordHash, final String role, final String status) {
        jdbcTemplate.update("""
                insert into employees(id, full_name, username, password_hash, role, status)
                values (:id, :fullName, :username, :passwordHash, :role, :status)
                """, Map.of("id", id, "fullName", fullName, "username", username,
                "passwordHash", passwordHash, "role", role, "status", status));
        return findEmployee(id).orElseThrow();
    }

    @Override
    public Optional<AdminEmployeeResult> updateEmployeeStatus(final UUID id, final String status) {
        jdbcTemplate.update("""
                update employees set status = :status, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "status", status));
        return findEmployee(id);
    }

    @Override
    public Optional<AdminEmployeeResult> updateEmployeeRole(final UUID id, final String role) {
        jdbcTemplate.update("""
                update employees set role = :role, updated_at = current_timestamp where id = :id
                """, Map.of("id", id, "role", role));
        return findEmployee(id);
    }

    @Override
    public List<AdminEmployeeResult> listEmployees() {
        return jdbcTemplate.query("""
                select id, full_name, username, role, status
                from employees order by username
                """, Map.of(), (rs, rowNum) -> new AdminEmployeeResult(
                rs.getObject("id", UUID.class),
                rs.getString("full_name"),
                rs.getString("username"),
                rs.getString("role"),
                rs.getString("status")
        ));
    }

    private Optional<AdminCourtResult> findCourt(final UUID id) {
        return listOne("""
                select id, code, base_price_per_hour, location_note, status from courts where id = :id
                """, Map.of("id", id), (rs, rowNum) -> new AdminCourtResult(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getBigDecimal("base_price_per_hour"),
                rs.getString("location_note"),
                rs.getString("status")));
    }

    private Optional<AdminServiceItemResult> findServiceItem(final UUID id) {
        return listOne("""
                select id, name, type, price, stock_quantity, status from service_items where id = :id
                """, Map.of("id", id), (rs, rowNum) -> new AdminServiceItemResult(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("type"),
                rs.getBigDecimal("price"),
                rs.getInt("stock_quantity"),
                rs.getString("status")));
    }

    private Optional<AdminPromotionResult> findPromotion(final UUID id) {
        return listOne("""
                select id, code, discount_type, discount_value, remaining_quantity, expired_at, status
                from promotions where id = :id
                """, Map.of("id", id), (rs, rowNum) -> new AdminPromotionResult(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getString("discount_type"),
                rs.getBigDecimal("discount_value"),
                rs.getInt("remaining_quantity"),
                rs.getTimestamp("expired_at").toLocalDateTime(),
                rs.getString("status")));
    }

    private Optional<AdminEmployeeResult> findEmployee(final UUID id) {
        return listOne("""
                select id, full_name, username, role, status from employees where id = :id
                """, Map.of("id", id), (rs, rowNum) -> new AdminEmployeeResult(
                rs.getObject("id", UUID.class),
                rs.getString("full_name"),
                rs.getString("username"),
                rs.getString("role"),
                rs.getString("status")));
    }

    private boolean exists(final String sql, final Map<String, Object> parameters) {
        final Integer count = jdbcTemplate.queryForObject(sql, parameters, Integer.class);
        return count != null && count > 0;
    }

    private <T> Optional<T> listOne(final String sql, final Map<String, Object> parameters,
                                    final org.springframework.jdbc.core.RowMapper<T> mapper) {
        return jdbcTemplate.query(sql, parameters, mapper).stream().findFirst();
    }

    private String nullable(final String value) {
        return value == null || value.isBlank() ? "" : value;
    }
}
