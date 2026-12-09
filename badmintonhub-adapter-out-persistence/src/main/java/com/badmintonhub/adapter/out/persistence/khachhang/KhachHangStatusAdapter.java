package com.badmintonhub.adapter.out.persistence.khachhang;

import com.badmintonhub.application.khachhang.port.out.KhachHangStatusPort;
import com.badmintonhub.domain.khachhang.KhachHangId;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
class KhachHangStatusAdapter implements KhachHangStatusPort {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    KhachHangStatusAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<String> findStatusById(final KhachHangId khachhangId) {
        if (khachhangId == null) {
            return Optional.empty();
        }
        return jdbcTemplate.query("""
                        select status from khachhangs where id = :id
                        """, Map.of("id", khachhangId.value()), (rs, rowNum) -> rs.getString("status"))
                .stream()
                .findFirst();
    }
}
