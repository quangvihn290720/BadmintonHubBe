package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.lichdat.command.ApplyKhuyenMaiCommand;
import com.badmintonhub.application.lichdat.command.CancelLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.ApplyKhuyenMaiUseCase;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.result.ApplyKhuyenMaiResult;
import com.badmintonhub.application.lichdat.result.CancelLichDatResult;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.khuyenmai.port.out.KhuyenMaiRepository;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.khuyenmai.KhuyenMai;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Objects;

public class LichDatKhuyenMaiCancellationApplicationService implements ApplyKhuyenMaiUseCase, CancelLichDatUseCase {

    private final LichDatRepository lichdatRepository;
    private final KhuyenMaiRepository khuyenmaiRepository;
    private final ThanhToanRepository thanhtoanRepository;
    private final LoaiSanPricingPort loaisanPricingPort;
    private final LichDatEventPublisher lichdatEventPublisher;
    private final AuditLogPort auditLogPort;
    private final NotificationPort notificationPort;

    public LichDatKhuyenMaiCancellationApplicationService(final LichDatRepository lichdatRepository,
                                                          final KhuyenMaiRepository khuyenmaiRepository,
                                                          final ThanhToanRepository thanhtoanRepository,
                                                          final LoaiSanPricingPort loaisanPricingPort,
                                                          final LichDatEventPublisher lichdatEventPublisher,
                                                          final AuditLogPort auditLogPort,
                                                          final NotificationPort notificationPort) {
        this.lichdatRepository = Objects.requireNonNull(lichdatRepository);
        this.khuyenmaiRepository = Objects.requireNonNull(khuyenmaiRepository);
        this.thanhtoanRepository = Objects.requireNonNull(thanhtoanRepository);
        this.loaisanPricingPort = Objects.requireNonNull(loaisanPricingPort);
        this.lichdatEventPublisher = Objects.requireNonNull(lichdatEventPublisher);
        this.auditLogPort = Objects.requireNonNull(auditLogPort);
        this.notificationPort = Objects.requireNonNull(notificationPort);
    }

    @Override
    public ApplyKhuyenMaiResult applyKhuyenMai(final ApplyKhuyenMaiCommand command) {
        final LichDat lichdat = findLichDat(command.lichdatId());
        if (lichdat.getStatus() != TrangThaiLichDat.DA_COC && lichdat.getStatus() != TrangThaiLichDat.DANG_CHOI) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "KhuyenMai can only be applied to active lichdat");
        }
        if (lichdat.getKhuyenMaiId() != null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "A khuyenmai has already been applied");
        }
        final KhuyenMai khuyenmai = khuyenmaiRepository.findByCode(command.khuyenmaiCode())
                .orElseThrow(() -> new BusinessException(ErrorCode.PROMOTION_NOT_SAN_SONG, "KhuyenMai not available"));
        if (!khuyenmai.isAvailable(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.PROMOTION_NOT_SAN_SONG, "KhuyenMai not available");
        }

        final Money discountAmount = khuyenmai.calculateDiscount(payableAmount(lichdat));
        if (!khuyenmaiRepository.consumeIfAvailable(khuyenmai.id())) {
            throw new BusinessException(ErrorCode.PROMOTION_NOT_SAN_SONG, "KhuyenMai not available");
        }

        lichdat.applyKhuyenMai(khuyenmai.id(), discountAmount);
        final LichDat savedLichDat = lichdatRepository.save(lichdat);
        lichdatEventPublisher.publishKhuyenMaiApplied(savedLichDat, khuyenmai.code());
        auditLogPort.record(command.nhanvienId().value(),
                "PROMOTION_APPLIED",
                "LichDat",
                savedLichDat.getId().value(),
                "{\"khuyenmaiCode\":\"%s\"}".formatted(khuyenmai.code()));

        return new ApplyKhuyenMaiResult(savedLichDat.getId(),
                khuyenmai.code(),
                savedLichDat.getDiscountAmount(),
                savedLichDat.getStatus());
    }

    @Override
    public CancelLichDatResult cancelLichDat(final CancelLichDatCommand command) {
        final LichDat lichdat = findLichDat(command.lichdatId());
        final Money refundAmount = command.refundAmount() == null ? Money.zero() : command.refundAmount();
        if (refundAmount.amount().compareTo(lichdat.getDepositAmount().amount()) > 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Refund must not exceed the deposit");
        }
        lichdat.cancel(command.reason());
        final LichDat savedLichDat = lichdatRepository.save(lichdat);

        ThanhToan refundThanhToan = null;
        if (refundAmount.amount().signum() > 0) {
            final NhanVienId nhanvienId = command.nhanvienId();
            refundThanhToan = thanhtoanRepository.save(ThanhToan.success(savedLichDat.getId(),
                    nhanvienId,
                    LoaiGiaoDich.HOAN_TIEN,
                    thanhtoanMethod(command),
                    refundAmount,
                    command.transactionCode()));
            lichdatEventPublisher.publishThanhToanCreated(refundThanhToan);
            auditLogPort.record(nhanvienId.value(),
                    "HOAN_TIEN_PAYMENT_CREATED",
                    "ThanhToan",
                    refundThanhToan.getId().value(),
                    "{\"type\":\"HOAN_TIEN\",\"amount\":%s}".formatted(refundAmount.amount().toPlainString()));
        }

        lichdatEventPublisher.publishLichDatCancelled(savedLichDat);
        auditLogPort.record(command.nhanvienId().value(),
                "BOOKING_DA_HUY",
                "LichDat",
                savedLichDat.getId().value(),
                "{\"status\":\"DA_HUY\"}");
        return new CancelLichDatResult(savedLichDat.getId(),
                savedLichDat.getLichDatCode(),
                savedLichDat.getStatus(),
                savedLichDat.getCancelledReason(),
                refundAmount,
                refundThanhToan == null ? null : refundThanhToan.getId());
    }

    private LichDat findLichDat(final com.badmintonhub.domain.lichdat.LichDatId lichdatId) {
        return lichdatRepository.findByIdForUpdate(lichdatId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "LichDat not found"));
    }

    private Money payableAmount(final LichDat lichdat) {
        return effectiveLoaiSanAmount(lichdat).add(lichdat.getOvertimeAmount())
                .add(lichdat.getServiceAmount())
                .subtract(lichdat.getDepositAmount());
    }

    private Money effectiveLoaiSanAmount(final LichDat lichdat) {
        if (lichdat.getLoaiSanAmount().amount().signum() > 0) {
            return lichdat.getLoaiSanAmount();
        }
        final long minutes =
                Duration.between(lichdat.getTimeRange().startTime(), lichdat.getTimeRange().endTime()).toMinutes();
        final BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return loaisanPricingPort.basePricePerHour(lichdat.getLoaiSanId()).multiply(hours);
    }

    private PhuongThuc thanhtoanMethod(final CancelLichDatCommand command) {
        return command.refundPhuongThuc() == null ? PhuongThuc.TIEN_MAT : command.refundPhuongThuc();
    }
}


