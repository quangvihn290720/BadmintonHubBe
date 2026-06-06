package com.badmintonhub.adapter.out.persistence.query;

import com.badmintonhub.application.query.port.out.FrontendQueryRepository;
import com.badmintonhub.application.query.result.BookingDetailResult;
import com.badmintonhub.application.query.result.BookingServiceItemSummaryResult;
import com.badmintonhub.application.query.result.CourtSummaryResult;
import com.badmintonhub.application.query.result.PaymentSummaryResult;
import com.badmintonhub.application.query.result.PromotionSummaryResult;
import com.badmintonhub.application.query.result.ScheduleBookingResult;
import com.badmintonhub.application.query.result.ServiceItemSummaryResult;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class FrontendQueryRepositoryAdapter implements FrontendQueryRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    FrontendQueryRepositoryAdapter(final NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<CourtSummaryResult> listCourts() {
        return jdbcTemplate.query("""
                select id, code, base_price_per_hour, location_note, status
                from courts
                where status = 'AVAILABLE'
                order by code
                """, Map.of(), (rs, rowNum) -> new CourtSummaryResult(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getBigDecimal("base_price_per_hour"),
                rs.getString("location_note"),
                rs.getString("status")
        ));
    }

    @Override
    public List<ServiceItemSummaryResult> listServiceItems() {
        return jdbcTemplate.query("""
                select id, name, type, price, stock_quantity, status
                from service_items
                where status = 'ACTIVE'
                order by type, name
                """, Map.of(), (rs, rowNum) -> new ServiceItemSummaryResult(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("type"),
                rs.getBigDecimal("price"),
                rs.getInt("stock_quantity"),
                rs.getString("status")
        ));
    }

    @Override
    public List<PromotionSummaryResult> listAvailablePromotions() {
        return jdbcTemplate.query("""
                select id, code, discount_type, discount_value, remaining_quantity, expired_at, status
                from promotions
                where status = 'ACTIVE'
                  and remaining_quantity > 0
                  and expired_at > current_timestamp
                order by expired_at, code
                """, Map.of(), (rs, rowNum) -> new PromotionSummaryResult(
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
    public Optional<BookingDetailResult> findBookingDetail(final UUID bookingId) {
        final List<BookingDetailResult> results = jdbcTemplate.query("""
                select id, booking_code, customer_id, employee_id, court_id, promotion_id,
                       start_time, end_time, actual_end_time, deposit_amount, court_amount,
                       overtime_amount, service_amount, discount_amount, final_amount,
                       status, cancelled_reason
                from bookings
                where id = :bookingId
                """, Map.of("bookingId", bookingId), (rs, rowNum) -> new BookingDetailResult(
                rs.getObject("id", UUID.class),
                rs.getString("booking_code"),
                rs.getObject("customer_id", UUID.class),
                rs.getObject("employee_id", UUID.class),
                rs.getObject("court_id", UUID.class),
                rs.getObject("promotion_id", UUID.class),
                rs.getTimestamp("start_time").toLocalDateTime(),
                rs.getTimestamp("end_time").toLocalDateTime(),
                rs.getTimestamp("actual_end_time") == null ? null : rs.getTimestamp("actual_end_time").toLocalDateTime(),
                rs.getBigDecimal("deposit_amount"),
                rs.getBigDecimal("court_amount"),
                rs.getBigDecimal("overtime_amount"),
                rs.getBigDecimal("service_amount"),
                rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("final_amount"),
                rs.getString("status"),
                rs.getString("cancelled_reason"),
                serviceItems(bookingId),
                payments(bookingId)
        ));
        return results.stream().findFirst();
    }

    @Override
    public List<ScheduleBookingResult> schedule(final LocalDate date) {
        return jdbcTemplate.query("""
                select b.id, b.booking_code, b.court_id, c.code as court_code,
                       b.start_time, b.end_time, b.status, b.deposit_amount, b.customer_id,
                       cust.full_name as customer_name, cust.phone_number as customer_phone,
                       b.actual_end_time, b.court_amount, b.overtime_amount, b.service_amount,
                       b.discount_amount, b.final_amount
                from bookings b
                join courts c on c.id = b.court_id
                left join customers cust on cust.id = b.customer_id
                where b.start_time < :endOfDay
                  and b.end_time >= :startOfDay
                  and b.status in ('PENDING_DEPOSIT', 'DEPOSITED', 'PLAYING', 'COMPLETED')
                order by c.code, b.start_time
                """, Map.of("startOfDay", date.atStartOfDay(), "endOfDay", date.plusDays(1).atStartOfDay()),
                (rs, rowNum) -> new ScheduleBookingResult(
                        rs.getObject("id", UUID.class),
                        rs.getString("booking_code"),
                        rs.getObject("court_id", UUID.class),
                        rs.getString("court_code"),
                        rs.getTimestamp("start_time").toLocalDateTime(),
                        rs.getTimestamp("end_time").toLocalDateTime(),
                        rs.getString("status"),
                        rs.getBigDecimal("deposit_amount"),
                        rs.getObject("customer_id", UUID.class),
                        rs.getString("customer_name"),
                        rs.getString("customer_phone"),
                        rs.getTimestamp("actual_end_time") == null ? null : rs.getTimestamp("actual_end_time").toLocalDateTime(),
                        rs.getBigDecimal("court_amount"),
                        rs.getBigDecimal("overtime_amount"),
                        rs.getBigDecimal("service_amount"),
                        rs.getBigDecimal("discount_amount"),
                        rs.getBigDecimal("final_amount"),
                        serviceItems(rs.getObject("id", UUID.class))
                ));
    }

    private List<BookingServiceItemSummaryResult> serviceItems(final UUID bookingId) {
        return jdbcTemplate.query("""
                select bsi.service_item_id, si.name, bsi.quantity, bsi.unit_price,
                       bsi.quantity * bsi.unit_price as line_total
                from booking_service_items bsi
                join service_items si on si.id = bsi.service_item_id
                where bsi.booking_id = :bookingId
                order by bsi.created_at
                """, Map.of("bookingId", bookingId), (rs, rowNum) -> new BookingServiceItemSummaryResult(
                rs.getObject("service_item_id", UUID.class),
                rs.getString("name"),
                rs.getInt("quantity"),
                rs.getBigDecimal("unit_price"),
                rs.getBigDecimal("line_total")
        ));
    }

    private List<PaymentSummaryResult> payments(final UUID bookingId) {
        return jdbcTemplate.query("""
                select id, payment_type, payment_method, amount, status, paid_at
                from payments
                where booking_id = :bookingId
                order by paid_at
                """, Map.of("bookingId", bookingId), (rs, rowNum) -> new PaymentSummaryResult(
                rs.getObject("id", UUID.class),
                rs.getString("payment_type"),
                rs.getString("payment_method"),
                rs.getBigDecimal("amount"),
                rs.getString("status"),
                rs.getTimestamp("paid_at").toLocalDateTime()
        ));
    }
}
