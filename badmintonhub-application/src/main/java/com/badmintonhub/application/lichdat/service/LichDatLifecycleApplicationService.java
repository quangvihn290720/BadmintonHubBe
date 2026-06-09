package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.application.lichdat.command.AddChiTietDichVuCommand;
import com.badmintonhub.application.lichdat.command.CheckInLichDatCommand;
import com.badmintonhub.application.lichdat.command.CheckOutLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.AddChiTietDichVuUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckOutLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.result.AddChiTietDichVuResult;
import com.badmintonhub.application.lichdat.result.TrangThaiLichDatResult;
import com.badmintonhub.application.lichdat.result.CheckOutLichDatResult;
import com.badmintonhub.application.chitietdichvu.port.out.ChiTietDichVuRepository;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.application.notification.NotificationChannel;
import com.badmintonhub.application.notification.NotificationCommand;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.application.dichvu.port.out.DichVuRepository;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.chitietdichvu.ChiTietDichVu;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.dichvu.DichVu;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Objects;

public class LichDatLifecycleApplicationService implements CheckInLichDatUseCase, AddChiTietDichVuUseCase, CheckOutLichDatUseCase {

    private final LichDatRepository lichdatRepository;
    private final DichVuRepository dichVuRepository;
    private final ChiTietDichVuRepository chiTietDichVuRepository;
    private final ThanhToanRepository thanhtoanRepository;
    private final LoaiSanPricingPort loaisanPricingPort;
    private final LichDatEventPublisher lichdatEventPublisher;
    private final AuditLogPort auditLogPort;
    private final NotificationPort notificationPort;

    public LichDatLifecycleApplicationService(final LichDatRepository lichdatRepository, final DichVuRepository dichVuRepository, final ChiTietDichVuRepository chiTietDichVuRepository, final ThanhToanRepository thanhtoanRepository, final LoaiSanPricingPort loaisanPricingPort, final LichDatEventPublisher lichdatEventPublisher, final AuditLogPort auditLogPort, final NotificationPort notificationPort) {
        this.lichdatRepository = Objects.requireNonNull(lichdatRepository);
        this.dichVuRepository = Objects.requireNonNull(dichVuRepository);
        this.chiTietDichVuRepository = Objects.requireNonNull(chiTietDichVuRepository);
        this.thanhtoanRepository = Objects.requireNonNull(thanhtoanRepository);
        this.loaisanPricingPort = Objects.requireNonNull(loaisanPricingPort);
        this.lichdatEventPublisher = Objects.requireNonNull(lichdatEventPublisher);
        this.auditLogPort = Objects.requireNonNull(auditLogPort);
        this.notificationPort = Objects.requireNonNull(notificationPort);
    }

    @Override
    public TrangThaiLichDatResult checkIn(final CheckInLichDatCommand command) {
        final LichDat lichdat = findLichDat(command.lichdatId());
        lichdat.checkIn();
        final LichDat savedLichDat = lichdatRepository.save(lichdat);
        lichdatEventPublisher.publishLichDatCheckedIn(savedLichDat);
        auditLogPort.record(command.nhanvienId().value(), "BOOKING_CHECKED_IN", "LichDat", savedLichDat.getId().value(), "{\"status\":\"DANG_CHOI\"}");
        notifyTelegram("LichDat checked in", "LichDat %s da check-in".formatted(savedLichDat.getLichDatCode()));
        return new TrangThaiLichDatResult(savedLichDat.getId(), savedLichDat.getLichDatCode(), savedLichDat.getStatus());
    }

    @Override
    public AddChiTietDichVuResult addDichVu(final AddChiTietDichVuCommand command) {
        final LichDat lichdat = findLichDat(command.lichdatId());
        final DichVu dichVu = dichVuRepository.findById(command.dichVuId()).orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Service item not found"));

        if (!dichVuRepository.decreaseStockIfEnough(command.dichVuId(), command.quantity())) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "Insufficient stock");
        }

        final ChiTietDichVu item = ChiTietDichVu.create(lichdat.getId(), dichVu.id(), command.quantity(), dichVu.price(), command.note());
        lichdat.addServiceAmount(item.lineTotal());
        final ChiTietDichVu savedItem = chiTietDichVuRepository.save(item);
        final LichDat savedLichDat = lichdatRepository.save(lichdat);

        lichdatEventPublisher.publishDichVuAdded(savedLichDat, savedItem);
        auditLogPort.record(command.nhanvienId().value(), "BOOKING_SERVICE_ITEM_ADDED", "LichDat", savedLichDat.getId().value(), "{\"quantity\":%d}".formatted(command.quantity()));

        return new AddChiTietDichVuResult(savedLichDat.getId(), savedItem.getDichVuId(), savedItem.getQuantity(), savedItem.getUnitPrice(), savedItem.lineTotal(), savedLichDat.getServiceAmount());
    }

    @Override
    public CheckOutLichDatResult checkOut(final CheckOutLichDatCommand command) {
        final LichDat lichdat = findLichDat(command.lichdatId());
        if (lichdat.getStatus() == TrangThaiLichDat.HOAN_THANH) {
            return completedCheckoutResult(lichdat);
        }
        if (lichdat.getStatus() != TrangThaiLichDat.DANG_CHOI) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Only playing lichdat can be completed");
        }
        final Money loaisanAmount = calculateLoaiSanAmount(lichdat, command);
        final Money overtimeAmount = command.overtimeAmount() == null ? Money.zero() : command.overtimeAmount();
        final Money discountAmount = lichdat.getDiscountAmount();
        final Money serviceAmount = lichdat.getServiceAmount();

        lichdat.complete(command.actualEndTime(), loaisanAmount, overtimeAmount, serviceAmount, discountAmount);
        final LichDat savedLichDat = lichdatRepository.save(lichdat);

        ThanhToan thanhtoan = null;
        if (savedLichDat.getFinalAmount().amount().signum() > 0 && !thanhtoanRepository.existsSuccessfulByLichDatIdAndType(savedLichDat.getId(), LoaiGiaoDich.THANH_TOAN_CUOI_BUOI)) {
            thanhtoan = thanhtoanRepository.save(ThanhToan.success(savedLichDat.getId(), command.nhanvienId(), LoaiGiaoDich.THANH_TOAN_CUOI_BUOI, thanhtoanMethod(command), savedLichDat.getFinalAmount(), command.transactionCode()));
            lichdatEventPublisher.publishThanhToanCreated(thanhtoan);
            auditLogPort.record(command.nhanvienId().value(), "PAYMENT_CREATED", "ThanhToan", thanhtoan.getId().value(), "{\"type\":\"THANH_TOAN_CUOI_BUOI\"}");
        } else if (savedLichDat.getFinalAmount().amount().signum() > 0) {
            thanhtoan = thanhtoanRepository.findSuccessfulByLichDatIdAndType(savedLichDat.getId(), LoaiGiaoDich.THANH_TOAN_CUOI_BUOI).orElse(null);
        }

        lichdatEventPublisher.publishLichDatCompleted(savedLichDat);
        auditLogPort.record(command.nhanvienId().value(), "BOOKING_CHECKED_OUT", "LichDat", savedLichDat.getId().value(), "{\"status\":\"HOAN_THANH\"}");
        notifyTelegram("LichDat checked out", "LichDat %s da check-out, final amount %s".formatted(savedLichDat.getLichDatCode(), savedLichDat.getFinalAmount().amount()));

        return toCheckOutResult(savedLichDat, thanhtoan);
    }

    private CheckOutLichDatResult completedCheckoutResult(final LichDat lichdat) {
        final ThanhToan thanhtoan = thanhtoanRepository.findSuccessfulByLichDatIdAndType(lichdat.getId(), LoaiGiaoDich.THANH_TOAN_CUOI_BUOI).orElse(null);
        return toCheckOutResult(lichdat, thanhtoan);
    }

    private CheckOutLichDatResult toCheckOutResult(final LichDat lichdat, final ThanhToan thanhtoan) {
        return new CheckOutLichDatResult(lichdat.getId(), lichdat.getLichDatCode(), lichdat.getStatus(), lichdat.getLoaiSanAmount(), lichdat.getOvertimeAmount(), lichdat.getServiceAmount(), lichdat.getDiscountAmount(), lichdat.getDepositAmount(), lichdat.getFinalAmount(), thanhtoan == null ? null : thanhtoan.getId());
    }

    private LichDat findLichDat(final com.badmintonhub.domain.lichdat.LichDatId lichdatId) {
        return lichdatRepository.findById(lichdatId).orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "LichDat not found"));
    }

    private Money calculateLoaiSanAmount(final LichDat lichdat, final CheckOutLichDatCommand command) {
        final long minutes = Duration.between(lichdat.getTimeRange().startTime(), command.actualEndTime()).toMinutes();
        final BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return loaisanPricingPort.basePricePerHour(lichdat.getLoaiSanId()).multiply(hours);
    }

    private PhuongThuc thanhtoanMethod(final CheckOutLichDatCommand command) {
        return command.thanhtoanMethod() == null ? PhuongThuc.TIEN_MAT : command.thanhtoanMethod();
    }

    private void notifyTelegram(final String subject, final String message) {
        notificationPort.send(new NotificationCommand(NotificationChannel.TELEGRAM, subject, message));
    }
}


