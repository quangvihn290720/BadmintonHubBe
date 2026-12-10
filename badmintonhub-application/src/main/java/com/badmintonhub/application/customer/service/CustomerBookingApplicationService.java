package com.badmintonhub.application.customer.service;

import com.badmintonhub.application.customer.event.CustomerBookingNotification;
import com.badmintonhub.application.customer.port.in.CustomerBookingUseCase;
import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.CustomerBookingQueryPort;
import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.result.OccupiedSlotResult;
import com.badmintonhub.application.lichdat.command.CancelLichDatCommand;
import com.badmintonhub.application.lichdat.command.CheckInLichDatCommand;
import com.badmintonhub.application.lichdat.command.CreateLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.application.shared.DemoVulnerabilities;
import com.badmintonhub.application.shared.DomainEventPublisher;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.taikhoan.CustomerAccount;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Đặt sân tự phục vụ cho khách. Chống IDOR/BOLA: khachhangId luôn lấy từ tài khoản của token (không nhận từ request
 * body), mọi thao tác trên lichdatId đều kiểm tra quyền sở hữu và trả 404 nếu không thuộc về người gọi (không tiết lộ
 * sự tồn tại của đơn người khác).
 */
public class CustomerBookingApplicationService implements CustomerBookingUseCase {

    private static final Duration MIN_DURATION = Duration.ofMinutes(30);
    private static final Duration MAX_DURATION = Duration.ofHours(4);
    private static final Duration MAX_ADVANCE = Duration.ofDays(30);

    private final CustomerAccountRepository accounts;
    private final CustomerBookingQueryPort bookingQueries;
    private final LichDatRepository lichdatRepository;
    private final CreateLichDatUseCase createLichDatUseCase;
    private final CancelLichDatUseCase cancelLichDatUseCase;
    private final CheckInLichDatUseCase checkInLichDatUseCase;
    private final DomainEventPublisher events;
    private final NhanVienId onlinePortalStaffId;
    private final Duration cancelCutoff;
    private final Duration checkInEarly;
    private final Duration checkInLate;
    private final Clock clock;
    private final DemoVulnerabilities demo;

    public CustomerBookingApplicationService(final CustomerAccountRepository accounts,
                                             final CustomerBookingQueryPort bookingQueries,
                                             final LichDatRepository lichdatRepository,
                                             final CreateLichDatUseCase createLichDatUseCase,
                                             final CancelLichDatUseCase cancelLichDatUseCase,
                                             final CheckInLichDatUseCase checkInLichDatUseCase,
                                             final DomainEventPublisher events,
                                             final NhanVienId onlinePortalStaffId,
                                             final Duration cancelCutoff,
                                             final Duration checkInEarly,
                                             final Duration checkInLate,
                                             final Clock clock) {
        this(accounts, bookingQueries, lichdatRepository, createLichDatUseCase, cancelLichDatUseCase,
                checkInLichDatUseCase, events, onlinePortalStaffId, cancelCutoff, checkInEarly, checkInLate, clock,
                DemoVulnerabilities.NONE);
    }

    public CustomerBookingApplicationService(final CustomerAccountRepository accounts,
                                             final CustomerBookingQueryPort bookingQueries,
                                             final LichDatRepository lichdatRepository,
                                             final CreateLichDatUseCase createLichDatUseCase,
                                             final CancelLichDatUseCase cancelLichDatUseCase,
                                             final CheckInLichDatUseCase checkInLichDatUseCase,
                                             final DomainEventPublisher events,
                                             final NhanVienId onlinePortalStaffId,
                                             final Duration cancelCutoff,
                                             final Duration checkInEarly,
                                             final Duration checkInLate,
                                             final Clock clock,
                                             final DemoVulnerabilities demo) {
        this.demo = Objects.requireNonNull(demo);
        this.accounts = Objects.requireNonNull(accounts);
        this.bookingQueries = Objects.requireNonNull(bookingQueries);
        this.lichdatRepository = Objects.requireNonNull(lichdatRepository);
        this.createLichDatUseCase = Objects.requireNonNull(createLichDatUseCase);
        this.cancelLichDatUseCase = Objects.requireNonNull(cancelLichDatUseCase);
        this.checkInLichDatUseCase = Objects.requireNonNull(checkInLichDatUseCase);
        this.events = Objects.requireNonNull(events);
        this.onlinePortalStaffId = Objects.requireNonNull(onlinePortalStaffId);
        this.cancelCutoff = Objects.requireNonNull(cancelCutoff);
        this.checkInEarly = Objects.requireNonNull(checkInEarly);
        this.checkInLate = Objects.requireNonNull(checkInLate);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public CustomerBookingResult create(final UUID accountId,
                                        final UUID loaisanId,
                                        final LocalDateTime startTime,
                                        final LocalDateTime endTime) {
        return create(accountId, loaisanId, startTime, endTime, null);
    }

    @Override
    public CustomerBookingResult create(final UUID accountId,
                                        final UUID loaisanId,
                                        final LocalDateTime startTime,
                                        final LocalDateTime endTime,
                                        final UUID requestedKhachhangId) {
        final CustomerAccount account = requireUsableAccount(accountId);
        // Chủ đơn luôn lấy từ token. Chỉ stack demo lỗ hổng mới tin khachhangId do client gửi (mass assignment).
        final KhachHangId owner = demo.massAssignment() && requestedKhachhangId != null
                ? new KhachHangId(requestedKhachhangId)
                : account.getKhachHangId();
        if (loaisanId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Court is required");
        }
        final TimeRange timeRange = new TimeRange(startTime, endTime);
        final LocalDateTime now = LocalDateTime.now(clock);
        final Duration duration = Duration.between(startTime, endTime);
        if (!startTime.isAfter(now)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Start time must be in the future");
        }
        if (startTime.isAfter(now.plus(MAX_ADVANCE))) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Bookings can be made at most 30 days in advance");
        }
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Booking duration must be between 30 minutes and 4 hours");
        }

        final CreateLichDatResult created =
                createLichDatUseCase.createLichDat(new CreateLichDatCommand(owner,
                        onlinePortalStaffId,
                        new LoaiSanId(loaisanId),
                        timeRange,
                        Money.zero(),
                        PhuongThuc.TIEN_MAT,
                        null));
        final CustomerBookingResult result = bookingQueries.findOwned(owner, created.lichdatId().value())
                .orElseThrow(this::notFound);
        notify(CustomerBookingNotification.Type.CREATED, account, result);
        return result;
    }

    @Override
    public List<CustomerBookingResult> listMine(final UUID accountId) {
        return bookingQueries.listByKhachHang(requireUsableAccount(accountId).getKhachHangId());
    }

    @Override
    public CustomerBookingResult getMine(final UUID accountId, final UUID lichdatId) {
        return getOwned(requireUsableAccount(accountId), lichdatId);
    }

    @Override
    public CustomerBookingResult cancelMine(final UUID accountId, final UUID lichdatId, final String reason) {
        final CustomerAccount account = requireUsableAccount(accountId);
        final LichDat lichdat = loadOwned(account, lichdatId);
        if (LocalDateTime.now(clock).isAfter(lichdat.getTimeRange().startTime().minus(cancelCutoff))) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Online cancellation is only allowed at least " + cancelCutoff.toMinutes()
                            + " minutes before start time");
        }
        final String safeReason = reason == null || reason.isBlank() ? "Khach huy online" : reason.strip();
        cancelLichDatUseCase.cancelLichDat(new CancelLichDatCommand(lichdat.getId(),
                onlinePortalStaffId,
                safeReason.length() > 200 ? safeReason.substring(0, 200) : safeReason,
                Money.zero(),
                PhuongThuc.TIEN_MAT,
                null));
        final CustomerBookingResult result = getOwned(account, lichdatId);
        notify(CustomerBookingNotification.Type.CANCELLED, account, result);
        return result;
    }

    @Override
    public CustomerBookingResult checkInMine(final UUID accountId, final UUID lichdatId) {
        final CustomerAccount account = requireUsableAccount(accountId);
        final LichDat lichdat = loadOwned(account, lichdatId);
        final LocalDateTime now = LocalDateTime.now(clock);
        final LocalDateTime start = lichdat.getTimeRange().startTime();
        if (now.isBefore(start.minus(checkInEarly)) || now.isAfter(start.plus(checkInLate))) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Self check-in is only available from "
                    + checkInEarly.toMinutes() + " minutes before to " + checkInLate.toMinutes()
                    + " minutes after start time");
        }
        checkInLichDatUseCase.checkIn(new CheckInLichDatCommand(lichdat.getId(), onlinePortalStaffId));
        final CustomerBookingResult result = getOwned(account, lichdatId);
        notify(CustomerBookingNotification.Type.CHECKED_IN, account, result);
        return result;
    }

    @Override
    public List<OccupiedSlotResult> availability(final UUID accountId, final LocalDate date) {
        requireUsableAccount(accountId);
        final LocalDate today = LocalDate.now(clock);
        if (date == null || date.isBefore(today) || date.isAfter(today.plusDays(MAX_ADVANCE.toDays()))) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Date must be within the next 30 days");
        }
        return bookingQueries.occupiedSlots(date);
    }

    private CustomerAccount requireUsableAccount(final UUID accountId) {
        return accounts.findById(accountId).filter(CustomerAccount::isUsable)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "Customer account is not active"));
    }

    private LichDat loadOwned(final CustomerAccount account, final UUID lichdatId) {
        return lichdatRepository.findById(new LichDatId(lichdatId))
                .filter(lichdat -> demo.idor() || lichdat.isOwnedBy(account.getKhachHangId()))
                .orElseThrow(this::notFound);
    }

    private CustomerBookingResult getOwned(final CustomerAccount account, final UUID lichdatId) {
        return bookingQueries.findOwned(ownerFor(account, lichdatId), lichdatId).orElseThrow(this::notFound);
    }

    /**
     * Chủ đơn dùng để truy vấn: luôn là người gọi. Stack demo lỗ hổng (IDOR) thì tin lichdatId và lấy chủ thật của đơn,
     * nên ai biết mã đơn cũng đọc được.
     */
    private KhachHangId ownerFor(final CustomerAccount account, final UUID lichdatId) {
        if (!demo.idor()) {
            return account.getKhachHangId();
        }
        return lichdatRepository.findById(new LichDatId(lichdatId))
                .map(LichDat::getKhachHangId)
                .orElse(account.getKhachHangId());
    }

    private BusinessException notFound() {
        return new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Booking not found");
    }

    private void notify(final CustomerBookingNotification.Type type,
                        final CustomerAccount account,
                        final CustomerBookingResult booking) {
        events.publish(new CustomerBookingNotification(type,
                account.getId(),
                account.getEmail().value(),
                account.getFullName(),
                booking.lichdatId(),
                booking.lichdatCode(),
                booking.startTime(),
                booking.endTime()));
    }
}
