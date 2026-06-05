package com.badmintonhub.adapter.out.persistence.report;

import com.badmintonhub.application.report.port.out.RevenueReportRepository;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.result.SignedAmount;
import com.badmintonhub.domain.payment.PaymentMethod;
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
        final Money totalDeposit = sumPayment(params, "DEPOSIT");
        final Money totalFinal = sumPayment(params, "FINAL_PAYMENT");
        final Money totalRefund = sumPayment(params, "REFUND");
        final Money totalCourt = sumBooking(params, "court_amount", "COMPLETED");
        final Money totalService = sumBooking(params, "service_amount", "COMPLETED");
        final Money totalDiscount = sumBooking(params, "discount_amount", "COMPLETED");
        final long completedCount = countBookings(params, "COMPLETED");
        final long cancelledCount = countBookings(params, "CANCELLED");
        final Map<PaymentMethod, SignedAmount> breakdown = paymentBreakdown(params);
        return new DailyRevenueReportResult(date, totalCourt, totalService, totalDeposit, totalFinal,
                totalRefund, totalDiscount, totalDeposit.add(totalFinal).subtract(totalRefund),
                completedCount, cancelledCount, totalService, breakdown);
    }

    private Money sumPayment(final Map<String, Object> params, final String type) {
        final BigDecimal amount = jdbcTemplate.queryForObject("""
                select coalesce(sum(amount), 0)
                from payments
                where status = 'SUCCESS'
                  and payment_type = :type
                  and cast(paid_at as date) = :date
                """, withType(params, type), BigDecimal.class);
        return Money.of(amount == null ? BigDecimal.ZERO : amount);
    }

    private Money sumBooking(final Map<String, Object> params, final String column, final String status) {
        final BigDecimal amount = jdbcTemplate.queryForObject("""
                select coalesce(sum(%s), 0)
                from bookings
                where status = :status
                  and cast(updated_at as date) = :date
                """.formatted(column), withStatus(params, status), BigDecimal.class);
        return Money.of(amount == null ? BigDecimal.ZERO : amount);
    }

    private long countBookings(final Map<String, Object> params, final String status) {
        final Long count = jdbcTemplate.queryForObject("""
                select count(*)
                from bookings
                where status = :status
                  and cast(updated_at as date) = :date
                """, withStatus(params, status), Long.class);
        return count == null ? 0 : count;
    }

    private Map<PaymentMethod, SignedAmount> paymentBreakdown(final Map<String, Object> params) {
        final Map<PaymentMethod, SignedAmount> result = new EnumMap<>(PaymentMethod.class);
        jdbcTemplate.query("""
                select payment_method, coalesce(sum(
                    case when payment_type = 'REFUND' then -amount else amount end
                ), 0) amount
                from payments
                where status = 'SUCCESS'
                  and cast(paid_at as date) = :date
                group by payment_method
                """, params, (RowCallbackHandler) row -> result.put(
                PaymentMethod.valueOf(row.getString("payment_method")),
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
