package com.badmintonhub.adapter.out.persistence.khunggio;

import com.badmintonhub.application.khunggio.port.out.KhungGioManagementRepository;
import com.badmintonhub.application.khunggio.result.KhungGioResult;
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
class KhungGioManagementRepositoryAdapter implements KhungGioManagementRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    KhungGioManagementRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<KhungGioResult> listKhungGios() {
        return jdbcTemplate.query("""
                select id, name, start_time, end_time, multiplier, effective_from, effective_to, status
                from khung_gio
                order by start_time, name
                """, Map.of(), (rs, rowNum) -> new KhungGioResult(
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
    public KhungGioResult createKhungGio(final String name, final LocalTime startTime, final LocalTime endTime,
                                           final BigDecimal multiplier, final LocalDate effectiveFrom,
                                           final LocalDate effectiveTo, final String status) {
        final UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                insert into khung_gio (id, name, start_time, end_time, multiplier, effective_from, effective_to, status)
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
    public KhungGioResult updateKhungGio(final UUID khungGioId, final String name, final LocalTime startTime,
                                           final LocalTime endTime, final BigDecimal multiplier,
                                           final LocalDate effectiveFrom, final LocalDate effectiveTo,
                                           final String status) {
        jdbcTemplate.update("""
                update khung_gio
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
                .addValue("id", khungGioId)
                .addValue("name", name)
                .addValue("startTime", startTime)
                .addValue("endTime", endTime)
                .addValue("multiplier", multiplier)
                .addValue("effectiveFrom", effectiveFrom)
                .addValue("effectiveTo", effectiveTo)
                .addValue("status", status));
        return byId(khungGioId);
    }

    @Override
    public KhungGioResult updateKhungGioStatus(final UUID khungGioId, final String status) {
        jdbcTemplate.update("""
                update khung_gio
                set status = :status,
                    updated_at = current_timestamp
                where id = :id
                """, Map.of("id", khungGioId, "status", status));
        return byId(khungGioId);
    }

    private KhungGioResult byId(final UUID id) {
        return jdbcTemplate.query("""
                select id, name, start_time, end_time, multiplier, effective_from, effective_to, status
                from khung_gio
                where id = :id
                """, Map.of("id", id), (rs, rowNum) -> new KhungGioResult(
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

