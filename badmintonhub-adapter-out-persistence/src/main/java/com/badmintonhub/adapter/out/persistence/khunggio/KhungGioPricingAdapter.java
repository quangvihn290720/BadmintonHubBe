package com.badmintonhub.adapter.out.persistence.khunggio;

import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Component
class KhungGioPricingAdapter implements KhungGioPricingPort {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    KhungGioPricingAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public KhungGioSnapshot resolveAt(final LocalDateTime instant) {
        return jdbcTemplate.query("""
                                select id, multiplier
                                from khung_gio
                                where status = 'ACTIVE'
                                  and effective_from <= :bookingDate
                                  and (effective_to is null or effective_to >= :bookingDate)
                                  and start_time <= :bookingTime
                                  and end_time > :bookingTime
                                order by multiplier desc, start_time
                                limit 1
                                """, Map.of("bookingDate", instant.toLocalDate(), "bookingTime", instant.toLocalTime()),
                        (rs, rowNum) -> new KhungGioSnapshot(rs.getObject("id", UUID.class), rs.getBigDecimal("multiplier")))
                .stream()
                .findFirst()
                .orElse(new KhungGioSnapshot(null, BigDecimal.ONE));
    }

    @Override
    public BigDecimal multiplierAt(final LocalDateTime instant) {
        return resolveAt(instant).heSoGia();
    }
}
