package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.lichdat.DepositPolicy;
import com.badmintonhub.application.lichdat.result.DepositQuoteResult;
import com.badmintonhub.application.lichdat.port.in.QuoteDepositUseCase;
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

public class LichDatApplicationService implements CreateLichDatUseCase, QuoteDepositUseCase {

    private static final NhanVienId QUOTE_STAFF = new NhanVienId(new java.util.UUID(0L, 0L));

    private final LichDatRepository lichdatRepository;
    private final LoaiSanAvailabilityPort loaisanAvailabilityPort;
    private final LichDatCodeGenerator lichdatCodeGenerator;
    private final LichDatSlotLockPort lichdatSlotLockPort;
    private final LichDatEventPublisher lichdatEventPublisher;
    private final ThanhToanRepository thanhtoanRepository;
    private final NotificationPort notificationPort;
    private final KhachHangStatusPort khachhangStatusPort;
    private final LichDatPricingCalculator pricingCalculator;
    private final DepositPolicy depositPolicy;

    public LichDatApplicationService(final LichDatRepository lichdatRepository,
                                     final LoaiSanAvailabilityPort loaisanAvailabilityPort,
                                     final LichDatCodeGenerator lichdatCodeGenerator,
                                     final LichDatSlotLockPort lichdatSlotLockPort,
                                     final LichDatEventPublisher lichdatEventPublisher,
                                     final ThanhToanRepository thanhtoanRepository,
                                     final NotificationPort notificationPort,
                                     final KhachHangStatusPort khachhangStatusPort,
                                     final LichDatPricingCalculator pricingCalculator) {
        this(lichdatRepository, loaisanAvailabilityPort, lichdatCodeGenerator, lichdatSlotLockPort,
                lichdatEventPublisher, thanhtoanRepository, notificationPort, khachhangStatusPort, pricingCalculator,
                DepositPolicy.standard());
    }

    public LichDatApplicationService(final LichDatRepository lichdatRepository,
                                     final LoaiSanAvailabilityPort loaisanAvailabilityPort,
                                     final LichDatCodeGenerator lichdatCodeGenerator,
                                     final LichDatSlotLockPort lichdatSlotLockPort,
                                     final LichDatEventPublisher lichdatEventPublisher,
                                     final ThanhToanRepository thanhtoanRepository,
                                     final NotificationPort notificationPort,
                                     final KhachHangStatusPort khachhangStatusPort,
                                     final LichDatPricingCalculator pricingCalculator,
                                     final DepositPolicy depositPolicy) {
        this.depositPolicy = Objects.requireNonNull(depositPolicy);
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

            final String code = lichdatCodeGenerator.generate();
            final LichDat lichdat = command.awaitingOnlineDeposit()
                    ? LichDat.createAwaitingDeposit(code, command.khachhangId(), command.nhanvienId(),
                    command.loaisanId(), command.timeRange())
                    : LichDat.create(code, command.khachhangId(), command.nhanvienId(), command.loaisanId(),
                            command.timeRange());
            final KhungGioPricingPort.KhungGioSnapshot khungGio =
                    pricingCalculator.resolveKhungGioForCreate(command.timeRange().startTime());
            lichdat.assignKhungGio(khungGio.khungGioId(), khungGio.heSoGia());

            final Money estimatedAmount = estimateCourtFee(lichdat);
            final Money requiredDeposit = depositPolicy.minimumFor(estimatedAmount);
            final boolean collectsDepositNow = !command.awaitingOnlineDeposit();

            if (collectsDepositNow) {
                // Quầy phải thu đủ cọc tối thiểu ngay; không tin số tiền FE tự tính.
                depositPolicy.ensureSatisfiedBy(command.depositAmount(), estimatedAmount);
                if (command.depositAmount().amount().signum() > 0) {
                    lichdat.confirmDeposit(command.depositAmount());
                }
            }

            final LichDat savedLichDat = lichdatRepository.save(lichdat);

            if (collectsDepositNow && command.depositAmount().amount().signum() > 0) {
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
                    savedLichDat.getStatus(),
                    estimatedAmount,
                    requiredDeposit);
        } finally {
            lichdatSlotLockPort.release(command.loaisanId(), command.timeRange());
        }
    }

    @Override
    public DepositQuoteResult quoteDeposit(final LoaiSanId loaisanId, final TimeRange timeRange) {
        Objects.requireNonNull(loaisanId);
        Objects.requireNonNull(timeRange);
        // Đơn tạm chỉ để tính giá, không bao giờ được lưu.
        final LichDat draft = LichDat.create("QUOTE", null, QUOTE_STAFF, loaisanId, timeRange);
        final KhungGioPricingPort.KhungGioSnapshot khungGio =
                pricingCalculator.resolveKhungGioForCreate(timeRange.startTime());
        draft.assignKhungGio(khungGio.khungGioId(), khungGio.heSoGia());
        final Money estimatedAmount = estimateCourtFee(draft);
        return new DepositQuoteResult(estimatedAmount.amount(),
                depositPolicy.percent(),
                depositPolicy.minimumFor(estimatedAmount).amount());
    }

    private Money estimateCourtFee(final LichDat lichdat) {
        final Money estimate = pricingCalculator.calculateLoaiSanAmount(lichdat, lichdat.getTimeRange().endTime());
        return estimate == null ? Money.zero() : estimate;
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


