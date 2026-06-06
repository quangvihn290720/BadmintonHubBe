package com.badmintonhub.adapter.out.persistence.pricing;

import com.badmintonhub.application.pricing.port.out.PriceRuleManagementRepository;
import com.badmintonhub.application.pricing.result.PriceRuleResult;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
class PriceRuleManagementRepositoryAdapter implements PriceRuleManagementRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    PriceRuleManagementRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<PriceRuleResult> listPriceRules() {
        return jdbcTemplate.query("""
                select id, name, start_time, end_time, multiplier, effective_from, effective_to, status
                from price_rules
                order by start_time, name
                """, Map.of(), (rs, rowNum) -> new PriceRuleResult(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(),
                rs.getBigDecimal("multiplier"),
                rs.getDate("effective_from").toLocalDate(),
                rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate(),
                rs.getString("status")
        ));
    }

    @Override
    public PriceRuleResult createPriceRule(final String name, final LocalTime startTime, final LocalTime endTime,
                                           final BigDecimal multiplier, final LocalDate effectiveFrom,
                                           final LocalDate effectiveTo, final String status) {
        final UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                insert into price_rules (id, name, start_time, end_time, multiplier, effective_from, effective_to, status)
                values (:id, :name, :startTime, :endTime, :multiplier, :effectiveFrom, :effectiveTo, :status)
                """, new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("name", name)
                .addValue("startTime", startTime)
                .addValue("endTime", endTime)
                .addValue("multiplier", multiplier)
                .addValue("effectiveFrom", effectiveFrom)
                .addValue("effectiveTo", effectiveTo)
                .addValue("status", status));
        return byId(id);
    }

    @Override
    public PriceRuleResult updatePriceRule(final UUID priceRuleId, final String name, final LocalTime startTime,
                                           final LocalTime endTime, final BigDecimal multiplier,
                                           final LocalDate effectiveFrom, final LocalDate effectiveTo,
                                           final String status) {
        jdbcTemplate.update("""
                update price_rules
                set name = :name,
                    start_time = :startTime,
                    end_time = :endTime,
                    multiplier = :multiplier,
                    effective_from = :effectiveFrom,
                    effective_to = :effectiveTo,
                    status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, new MapSqlParameterSource()
                .addValue("id", priceRuleId)
                .addValue("name", name)
                .addValue("startTime", startTime)
                .addValue("endTime", endTime)
                .addValue("multiplier", multiplier)
                .addValue("effectiveFrom", effectiveFrom)
                .addValue("effectiveTo", effectiveTo)
                .addValue("status", status));
        return byId(priceRuleId);
    }

    @Override
    public PriceRuleResult updatePriceRuleStatus(final UUID priceRuleId, final String status) {
        jdbcTemplate.update("""
                update price_rules
                set status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", priceRuleId, "status", status));
        return byId(priceRuleId);
    }

    private PriceRuleResult byId(final UUID id) {
        return jdbcTemplate.query("""
                select id, name, start_time, end_time, multiplier, effective_from, effective_to, status
                from price_rules
                where id = :id
                """, Map.of("id", id), (rs, rowNum) -> new PriceRuleResult(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(),
                rs.getBigDecimal("multiplier"),
                rs.getDate("effective_from").toLocalDate(),
                rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate(),
                rs.getString("status")
        )).stream().findFirst().orElseThrow();
    }
}
