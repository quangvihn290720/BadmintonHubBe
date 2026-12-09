package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.domain.chitietdichvu.ChiTietDichVu;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
class OutboxLichDatEventPublisher implements LichDatEventPublisher {

    private static final String AGGREGATE_TYPE = "LichDat";
    private static final String PENDING_STATUS = "PENDING";

    private final OutboxEventJpaRepository outboxEventJpaRepository;
    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final LoaiSanJpaRepository loaiSanJpaRepository;

    OutboxLichDatEventPublisher(
            final OutboxEventJpaRepository outboxEventJpaRepository,
            final NamedParameterJdbcTemplate jdbcTemplate,
            final LoaiSanJpaRepository loaiSanJpaRepository
    ) {
        this.outboxEventJpaRepository = outboxEventJpaRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.loaiSanJpaRepository = loaiSanJpaRepository;
    }

    @Override
    public void publishLichDatCreated(final LichDat lichdat) {
        saveLichDatEvent(lichdat, "LichDatCreated", toCreatedPayload(lichdat));
    }

    @Override
    public void publishLichDatCheckedIn(final LichDat lichdat) {
        saveLichDatEvent(lichdat, "LichDatCheckedInEvent", toPayload(lichdat));
    }

    @Override
    public void publishDichVuAdded(final LichDat lichdat, final ChiTietDichVu item) {
        saveLichDatEvent(lichdat, "ChiTietDichVuAddedEvent", """
                {"lichdatId":"%s","dichVuId":"%s","quantity":%d,"unitPrice":%s}
                """.formatted(lichdat.getId().value(),
                item.getDichVuId().value(),
                item.getQuantity(),
                item.getUnitPrice().amount()).trim());
    }

    @Override
    public void publishLichDatCompleted(final LichDat lichdat) {
        saveLichDatEvent(lichdat, "LichDatCompletedEvent", toPayload(lichdat));
    }

    @Override
    public void publishKhuyenMaiApplied(final LichDat lichdat, final String khuyenmaiCode) {
        saveLichDatEvent(lichdat, "KhuyenMaiAppliedEvent", """
                {"lichdatId":"%s","khuyenmaiCode":"%s","discountAmount":%s}
                """.formatted(lichdat.getId().value(), khuyenmaiCode, lichdat.getDiscountAmount().amount()).trim());
    }

    @Override
    public void publishLichDatCancelled(final LichDat lichdat) {
        saveLichDatEvent(lichdat, "LichDatCancelledEvent", toPayload(lichdat));
    }

    @Override
    public void publishLichDatRescheduled(final LichDat lichdat) {
        saveLichDatEvent(lichdat, "LichDatRescheduledEvent", """
                {"lichdatId":"%s","lichdatCode":"%s","loaisanId":"%s","loaisanCode":"%s","startTime":"%s","endTime":"%s","status":"%s"}
                """.formatted(
                lichdat.getId().value(),
                jsonEscape(lichdat.getLichDatCode()),
                lichdat.getLoaiSanId().value(),
                jsonEscape(resolveLoaiSanCode(lichdat.getLoaiSanId())),
                lichdat.getTimeRange().startTime(),
                lichdat.getTimeRange().endTime(),
                lichdat.getStatus()).trim());
    }

    @Override
    public void publishThanhToanCreated(final ThanhToan thanhtoan) {
        final OutboxEventJpaEntity event = new OutboxEventJpaEntity();
        event.setId(UUID.randomUUID());
        event.setAggregateType("ThanhToan");
        event.setAggregateId(thanhtoan.getId().value());
        event.setEventType("ThanhToanCreatedEvent");
        event.setPayload("""
                {"thanhtoanId":"%s","lichdatId":"%s","type":"%s","amount":%s}
                """.formatted(thanhtoan.getId().value(),
                thanhtoan.getLichDatId().value(),
                thanhtoan.getType(),
                thanhtoan.getAmount().amount()).trim());
        event.setStatus(PENDING_STATUS);
        event.setCreatedAt(LocalDateTime.now());

        outboxEventJpaRepository.save(event);
    }

    private void saveLichDatEvent(final LichDat lichdat, final String eventType, final String payload) {
        final OutboxEventJpaEntity event = new OutboxEventJpaEntity();
        event.setId(UUID.randomUUID());
        event.setAggregateType(AGGREGATE_TYPE);
        event.setAggregateId(lichdat.getId().value());
        event.setEventType(eventType);
        event.setPayload(payload);
        event.setStatus(PENDING_STATUS);
        event.setCreatedAt(LocalDateTime.now());

        outboxEventJpaRepository.save(event);
    }

    private String toPayload(final LichDat lichdat) {
        return """
                {"lichdatId":"%s","lichdatCode":"%s","status":"%s"}
                """.formatted(lichdat.getId().value(), jsonEscape(lichdat.getLichDatCode()), lichdat.getStatus())
                .trim();
    }

    private String toCreatedPayload(final LichDat lichdat) {
        final CustomerSnapshot customer = resolveCustomer(lichdat.getKhachHangId());
        return """
                {"lichdatId":"%s","lichdatCode":"%s","status":"%s","startTime":"%s","endTime":"%s","depositAmount":%s,"loaisanCode":"%s","customerName":"%s","customerPhone":"%s"}
                """.formatted(
                lichdat.getId().value(),
                jsonEscape(lichdat.getLichDatCode()),
                lichdat.getStatus(),
                lichdat.getTimeRange().startTime(),
                lichdat.getTimeRange().endTime(),
                lichdat.getDepositAmount().amount(),
                jsonEscape(resolveLoaiSanCode(lichdat.getLoaiSanId())),
                jsonEscape(customer.name()),
                jsonEscape(customer.phone())
        ).trim();
    }

    private String resolveLoaiSanCode(final LoaiSanId loaiSanId) {
        return loaiSanJpaRepository.findById(loaiSanId.value())
                .map(LoaiSanJpaEntity::getCode)
                .orElse("—");
    }

    private CustomerSnapshot resolveCustomer(final KhachHangId khachhangId) {
        if (khachhangId == null) {
            return new CustomerSnapshot("Khách vãng lai", "—");
        }
        final var rows = jdbcTemplate.query("""
                        select full_name, phone_number
                        from khachhangs
                        where id = :id
                        """,
                new MapSqlParameterSource("id", khachhangId.value()),
                (rs, rowNum) -> new CustomerSnapshot(
                        Optional.ofNullable(rs.getString("full_name")).orElse("Khách"),
                        Optional.ofNullable(rs.getString("phone_number")).orElse("—")
                )
        );
        return rows.isEmpty() ? new CustomerSnapshot("Khách", "—") : rows.getFirst();
    }

    private static String jsonEscape(final String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private record CustomerSnapshot(String name, String phone) {
    }
}
