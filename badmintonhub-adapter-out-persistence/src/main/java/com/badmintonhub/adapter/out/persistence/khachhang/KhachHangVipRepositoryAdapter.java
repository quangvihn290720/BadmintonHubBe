package com.badmintonhub.adapter.out.persistence.khachhang;

import com.badmintonhub.application.khachhang.port.out.KhachHangVipRepository;
import com.badmintonhub.application.khachhang.result.KhachHangVipResult;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.shared.Money;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class KhachHangVipRepositoryAdapter implements KhachHangVipRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    KhachHangVipRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<KhachHangVipResult> findByKhachHangId(final KhachHangId khachhangId) {
        if (khachhangId == null) {
            return Optional.empty();
        }
        return jdbcTemplate.query("""
                select khachhang_id, diem_tich_luy, loai_the, tong_tien_da_chi
                from khach_hang_vip
                where khachhang_id = :id
                """, Map.of("id", khachhangId.value()), this::mapRow).stream().findFirst();
    }

    @Override
    public KhachHangVipResult accumulateAfterCheckout(final KhachHangId khachhangId, final Money paidAmount) {
        if (khachhangId == null || paidAmount.amount().signum() <= 0) {
            return null;
        }
        final int pointsToAdd = paidAmount.amount().divide(BigDecimal.valueOf(10000), 0, RoundingMode.DOWN).intValue();
        jdbcTemplate.update("""
                insert into khach_hang_vip (khachhang_id, diem_tich_luy, loai_the, tong_tien_da_chi, created_at, updated_at)
                values (:id, :points, :tier, :paid, current_timestamp, current_timestamp)
                on conflict (khachhang_id) do update
                set diem_tich_luy = khach_hang_vip.diem_tich_luy + :points,
                    tong_tien_da_chi = khach_hang_vip.tong_tien_da_chi + :paid,
                    updated_at = current_timestamp
                """, Map.of(
                "id", khachhangId.value(),
                "points", pointsToAdd,
                "paid", paidAmount.amount(),
                "tier", resolveTierFromTotal(pointsToAdd)
        ));

        final KhachHangVipResult current = findByKhachHangId(khachhangId).orElse(null);
        if (current == null) {
            return null;
        }
        final String tier = resolveTierFromTotal(current.diemTichLuy());
        if (!tier.equals(current.loaiThe())) {
            jdbcTemplate.update(
                    "update khach_hang_vip set loai_the = :tier, updated_at = current_timestamp where khachhang_id = :id",
                    Map.of("tier", tier, "id", khachhangId.value()));
            return findByKhachHangId(khachhangId).orElse(current);
        }
        return current;
    }

    private KhachHangVipResult mapRow(final java.sql.ResultSet rs, final int rowNum) throws java.sql.SQLException {
        return new KhachHangVipResult(
                rs.getObject("khachhang_id", UUID.class),
                rs.getInt("diem_tich_luy"),
                rs.getString("loai_the"),
                rs.getBigDecimal("tong_tien_da_chi")
        );
    }

    private String resolveTierFromTotal(final int totalPoints) {
        if (totalPoints >= 500) {
            return "VANG";
        }
        if (totalPoints >= 100) {
            return "BAC";
        }
        return "DONG";
    }
}
