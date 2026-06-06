package com.badmintonhub.adapter.out.persistence.customer;

import com.badmintonhub.application.customer.port.out.CustomerManagementRepository;
import com.badmintonhub.application.customer.result.CustomerResult;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class CustomerManagementRepositoryAdapter implements CustomerManagementRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    CustomerManagementRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<CustomerResult> listCustomers(final String keyword) {
        final String like = keyword == null || keyword.isBlank() ? "%" : "%" + keyword.trim().toLowerCase() + "%";
        return jdbcTemplate.query("""
                select c.id, c.full_name, c.phone_number, c.email, c.status, c.created_at,
                       count(b.id) as total_bookings
                from customers c
                left join bookings b on b.customer_id = c.id
                where lower(c.full_name) like :keyword
                   or lower(c.phone_number) like :keyword
                   or lower(coalesce(c.email, '')) like :keyword
                group by c.id, c.full_name, c.phone_number, c.email, c.status, c.created_at
                order by c.created_at desc, c.full_name
                """, Map.of("keyword", like), (rs, rowNum) -> new CustomerResult(
                rs.getObject("id", UUID.class),
                rs.getString("full_name"),
                rs.getString("phone_number"),
                rs.getString("email"),
                rs.getString("status"),
                rs.getLong("total_bookings"),
                rs.getTimestamp("created_at").toLocalDateTime()
        ));
    }

    @Override
    public Optional<CustomerResult> findByPhone(final String phoneNumber) {
        return listCustomers(phoneNumber).stream()
                .filter(customer -> customer.phoneNumber().equals(phoneNumber))
                .findFirst();
    }

    @Override
    public CustomerResult createCustomer(final String fullName, final String phoneNumber, final String email,
                                         final String status) {
        final UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                insert into customers (id, full_name, phone_number, email, status)
                values (:id, :fullName, :phoneNumber, :email, :status)
                """, new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("fullName", fullName)
                .addValue("phoneNumber", phoneNumber)
                .addValue("email", email)
                .addValue("status", status));
        return findByPhone(phoneNumber).orElseThrow();
    }

    @Override
    public CustomerResult updateCustomer(final UUID customerId, final String fullName, final String phoneNumber,
                                         final String email, final String status) {
        jdbcTemplate.update("""
                update customers
                set full_name = :fullName,
                    phone_number = :phoneNumber,
                    email = :email,
                    status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, new MapSqlParameterSource()
                .addValue("id", customerId)
                .addValue("fullName", fullName)
                .addValue("phoneNumber", phoneNumber)
                .addValue("email", email)
                .addValue("status", status));
        return findByPhone(phoneNumber).orElseThrow();
    }

    @Override
    public CustomerResult updateCustomerStatus(final UUID customerId, final String status) {
        jdbcTemplate.update("""
                update customers
                set status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", customerId, "status", status));
        return jdbcTemplate.query("""
                select c.id, c.full_name, c.phone_number, c.email, c.status, c.created_at,
                       count(b.id) as total_bookings
                from customers c
                left join bookings b on b.customer_id = c.id
                where c.id = :id
                group by c.id, c.full_name, c.phone_number, c.email, c.status, c.created_at
                """, Map.of("id", customerId), (rs, rowNum) -> new CustomerResult(
                rs.getObject("id", UUID.class),
                rs.getString("full_name"),
                rs.getString("phone_number"),
                rs.getString("email"),
                rs.getString("status"),
                rs.getLong("total_bookings"),
                rs.getTimestamp("created_at").toLocalDateTime()
        )).stream().findFirst().orElseThrow();
    }
}
