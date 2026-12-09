package com.badmintonhub.adapter.out.persistence.report;

import com.badmintonhub.application.report.port.out.RevenueReportRepository;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.result.SignedAmount;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.shared.Money;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

@Repository
class RevenueReportRepositoryAdapter implements RevenueReportRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    RevenueReportRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public DailyRevenueReportResult dailyRevenue(final LocalDate date) {
        final Map<String, Object> params = Map.of("date", Date.valueOf(date));
        final Money totalDeposit = sumThanhToan(params, "DAT_COC");
        final Money totalFinal = sumThanhToan(params, "THANH_TOAN_CUOI_BUOI");
        final Money totalRefund = sumThanhToan(params, "HOAN_TIEN");
        final Money totalLoaiSan = sumLichDat(params, "loaisan_amount", "HOAN_THANH");
        final Money totalService = sumLichDat(params, "service_amount", "HOAN_THANH");
        final Money totalDiscount = sumLichDat(params, "discount_amount", "HOAN_THANH");
        final long completedCount = countLichDats(params, "HOAN_THANH");
        final long cancelledCount = countLichDats(params, "DA_HUY");
        final Map<PhuongThuc, SignedAmount> breakdown = thanhtoanBreakdown(params);
        return new DailyRevenueReportResult(date,
                totalLoaiSan,
                totalService,
                totalDeposit,
                totalFinal,
                totalRefund,
                totalDiscount,
                totalDeposit.add(totalFinal).subtract(totalRefund),
                completedCount,
                cancelledCount,
                totalService,
                breakdown);
    }

    private Money sumThanhToan(final Map<String, Object> params, final String type) {
        final BigDecimal amount = jdbcTemplate.queryForObject("""
                select coalesce(sum(amount), 0)
                from thanhtoans
                where status = 'SUCCESS'
                  and thanhtoan_type = :type
                  and cast(paid_at as date) = :date
                """, withType(params, type), BigDecimal.class);
        return Money.of(amount == null ? BigDecimal.ZERO : amount);
    }

    private Money sumLichDat(final Map<String, Object> params, final String column, final String status) {
        final BigDecimal amount = jdbcTemplate.queryForObject("""
                select coalesce(sum(%s), 0)
                from lichdats
                where status = :status
                  and cast(updated_at as date) = :date
                """.formatted(column), withStatus(params, status), BigDecimal.class);
        return Money.of(amount == null ? BigDecimal.ZERO : amount);
    }

    private long countLichDats(final Map<String, Object> params, final String status) {
        final Long count = jdbcTemplate.queryForObject("""
                select count(*)
                from lichdats
                where status = :status
                  and cast(updated_at as date) = :date
                """, withStatus(params, status), Long.class);
        return count == null ? 0 : count;
    }

    private Map<PhuongThuc, SignedAmount> thanhtoanBreakdown(final Map<String, Object> params) {
        final Map<PhuongThuc, SignedAmount> result = new EnumMap<>(PhuongThuc.class);
        jdbcTemplate.query("""
                        select thanhtoan_method, coalesce(sum(
                            case when thanhtoan_type = 'HOAN_TIEN' then -amount else amount end
                        ), 0) amount
                        from thanhtoans
                        where status = 'SUCCESS'
                          and cast(paid_at as date) = :date
                        group by thanhtoan_method
                        """,
                params,
                (RowCallbackHandler) row -> result.put(PhuongThuc.valueOf(row.getString("thanhtoan_method")),
                        SignedAmount.of(row.getBigDecimal("amount"))));
        return result;
    }

    private Map<String, Object> withType(final Map<String, Object> params, final String type) {
        final java.util.HashMap<String, Object> values = new java.util.HashMap<>(params);
        values.put("type", type);
        return values;
    }

    private Map<String, Object> withStatus(final Map<String, Object> params, final String status) {
        final java.util.HashMap<String, Object> values = new java.util.HashMap<>(params);
        values.put("status", status);
        return values;
    }
}


