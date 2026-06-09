package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.chitietdichvu.ChiTietDichVu;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
class OutboxLichDatEventPublisher implements LichDatEventPublisher {

    private static final String AGGREGATE_TYPE = "LichDat";
    private static final String PENDING_STATUS = "PENDING";

    private final OutboxEventJpaRepository outboxEventJpaRepository;

    OutboxLichDatEventPublisher(final OutboxEventJpaRepository outboxEventJpaRepository) {
        this.outboxEventJpaRepository = outboxEventJpaRepository;
    }

    @Override
    public void publishLichDatCreated(final LichDat lichdat) {
        saveLichDatEvent(lichdat, "LichDatCreated", toPayload(lichdat));
    }

    @Override
    public void publishLichDatCheckedIn(final LichDat lichdat) {
        saveLichDatEvent(lichdat, "LichDatCheckedInEvent", toPayload(lichdat));
    }

    @Override
    public void publishDichVuAdded(final LichDat lichdat, final ChiTietDichVu item) {
        saveLichDatEvent(lichdat, "ChiTietDichVuAddedEvent", """
                {"lichdatId":"%s","dichVuId":"%s","quantity":%d,"unitPrice":%s}
                """.formatted(lichdat.getId().value(), item.getDichVuId().value(), item.getQuantity(), item.getUnitPrice().amount()).trim());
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
                {"lichdatId":"%s","lichdatCode":"%s","loaisanId":"%s","startTime":"%s","endTime":"%s","status":"%s"}
                """.formatted(
                lichdat.getId().value(),
                lichdat.getLichDatCode(),
                lichdat.getLoaiSanId().value(),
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
                """.formatted(thanhtoan.getId().value(), thanhtoan.getLichDatId().value(), thanhtoan.getType(), thanhtoan.getAmount().amount()).trim());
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
                """.formatted(lichdat.getId().value(), lichdat.getLichDatCode(), lichdat.getStatus()).trim();
    }
}

