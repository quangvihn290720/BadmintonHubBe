package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.lichdat.command.CreateLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatCodeGenerator;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.port.out.LichDatSlotLockPort;
import com.badmintonhub.application.khachhang.port.out.KhachHangStatusPort;
import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.lichdat.port.out.LoaiSanAvailabilityPort;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.util.Objects;

public class LichDatApplicationService implements CreateLichDatUseCase {

    private final LichDatRepository lichdatRepository;
    private final LoaiSanAvailabilityPort loaisanAvailabilityPort;
    private final LichDatCodeGenerator lichdatCodeGenerator;
    private final LichDatSlotLockPort lichdatSlotLockPort;
    private final LichDatEventPublisher lichdatEventPublisher;
    private final ThanhToanRepository thanhtoanRepository;
    private final NotificationPort notificationPort;
    private final KhachHangStatusPort khachhangStatusPort;
    private final LichDatPricingCalculator pricingCalculator;

    public LichDatApplicationService(final LichDatRepository lichdatRepository,
                                     final LoaiSanAvailabilityPort loaisanAvailabilityPort,
                                     final LichDatCodeGenerator lichdatCodeGenerator,
                                     final LichDatSlotLockPort lichdatSlotLockPort,
                                     final LichDatEventPublisher lichdatEventPublisher,
                                     final ThanhToanRepository thanhtoanRepository,
                                     final NotificationPort notificationPort,
                                     final KhachHangStatusPort khachhangStatusPort,
                                     final LichDatPricingCalculator pricingCalculator) {
        this.lichdatRepository = Objects.requireNonNull(lichdatRepository);
        this.loaisanAvailabilityPort = Objects.requireNonNull(loaisanAvailabilityPort);
        this.lichdatCodeGenerator = Objects.requireNonNull(lichdatCodeGenerator);
        this.lichdatSlotLockPort = Objects.requireNonNull(lichdatSlotLockPort);
        this.lichdatEventPublisher = Objects.requireNonNull(lichdatEventPublisher);
        this.thanhtoanRepository = Objects.requireNonNull(thanhtoanRepository);
        this.notificationPort = Objects.requireNonNull(notificationPort);
        this.khachhangStatusPort = Objects.requireNonNull(khachhangStatusPort);
        this.pricingCalculator = Objects.requireNonNull(pricingCalculator);
    }

    @Override
    public CreateLichDatResult createLichDat(final CreateLichDatCommand command) {
        Objects.requireNonNull(command);

        if (!loaisanAvailabilityPort.isLoaiSanAvailable(command.loaisanId())) {
            throw new BusinessException(ErrorCode.COURT_UNSAN_SONG, "LoaiSan is unavailable");
        }

        validateKhachHangNotBlacklisted(command);

        final boolean locked = lichdatSlotLockPort.acquire(command.loaisanId(), command.timeRange());

        if (!locked) {
            throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT,
                    "This loaisan is being booked by another request");
        }

        try {
            validateNoOverlappingLichDat(command);

            final LichDat lichdat = LichDat.create(lichdatCodeGenerator.generate(),
                    command.khachhangId(),
                    command.nhanvienId(),
                    command.loaisanId(),
                    command.timeRange());
            final KhungGioPricingPort.KhungGioSnapshot khungGio =
                    pricingCalculator.resolveKhungGioForCreate(command.timeRange().startTime());
            lichdat.assignKhungGio(khungGio.khungGioId(), khungGio.heSoGia());

            if (command.depositAmount().amount().signum() > 0) {
                lichdat.confirmDeposit(command.depositAmount());
            }

            final LichDat savedLichDat = lichdatRepository.save(lichdat);

            if (command.depositAmount().amount().signum() > 0) {
                final ThanhToan thanhtoan = ThanhToan.success(savedLichDat.getId(),
                        savedLichDat.getNhanVienId(),
                        LoaiGiaoDich.DAT_COC,
                        command.depositPhuongThuc(),
                        command.depositAmount(),
                        command.depositTransactionCode());
                final ThanhToan savedThanhToan = thanhtoanRepository.save(thanhtoan);
                lichdatEventPublisher.publishThanhToanCreated(savedThanhToan);
            }

            lichdatEventPublisher.publishLichDatCreated(savedLichDat);

            return new CreateLichDatResult(savedLichDat.getId(),
                    savedLichDat.getLichDatCode(),
                    savedLichDat.getStatus());
        } finally {
            lichdatSlotLockPort.release(command.loaisanId(), command.timeRange());
        }
    }

    private void validateKhachHangNotBlacklisted(final CreateLichDatCommand command) {
        if (command.khachhangId() == null) {
            return;
        }
        khachhangStatusPort.findStatusById(command.khachhangId())
                .filter("BLACKLIST"::equalsIgnoreCase)
                .ifPresent(ignored -> {
                    throw new BusinessException(ErrorCode.CUSTOMER_BLACKLIST, "KhachHang is blacklisted");
                });
    }

    private void validateNoOverlappingLichDat(final CreateLichDatCommand command) {
        final boolean existsOverlappingLichDat =
                lichdatRepository.existsOverlappingLichDat(command.loaisanId(), command.timeRange());

        if (existsOverlappingLichDat) {
            throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT,
                    "This loaisan already has a lichdat in the selected time range");
        }
    }
}


