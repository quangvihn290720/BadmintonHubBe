package com.badmintonhub.application.customer.service;

import java.util.Optional;

import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.application.payment.port.out.PaymentGatewayPort;
import com.badmintonhub.application.payment.PaymentIntentStatus;
import com.badmintonhub.application.customer.result.CustomerDepositResult;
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
    private static final int MAX_UNPAID_BOOKINGS = 3;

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
    private final PaymentGatewayPort payments;
    private final Duration depositTimeout;
    private final boolean paymentSimulationEnabled;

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
        this(accounts, bookingQueries, lichdatRepository, createLichDatUseCase, cancelLichDatUseCase,
                checkInLichDatUseCase, events, onlinePortalStaffId, cancelCutoff, checkInEarly, checkInLate, clock,
                demo, null, Duration.ofMinutes(10), false);
    }

    /**
     * @param payments                 cổng thanh toán tạo mã QR cọc; {@code null} thì đơn online vẫn ở CHO_COC
     * @param depositTimeout           thời hạn chuyển khoản cọc kể từ lúc giữ chỗ
     * @param paymentSimulationEnabled cho phép khách bấm "mô phỏng đã chuyển khoản" (chỉ dùng cho demo)
     */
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
                                             final DemoVulnerabilities demo,
                                             final PaymentGatewayPort payments,
                                             final Duration depositTimeout,
                                             final boolean paymentSimulationEnabled) {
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
        this.payments = payments;
        this.depositTimeout = Objects.requireNonNull(depositTimeout);
        this.paymentSimulationEnabled = paymentSimulationEnabled;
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

        ensureUnpaidQuota(accountId, owner);

        // Đơn online giữ chỗ ở CHO_COC; số tiền cọc do backend tính theo DepositPolicy, client không gửi số tiền.
        final CreateLichDatResult created = createLichDatUseCase.createLichDat(
                CreateLichDatCommand.onlineAwaitingDeposit(owner,
                        onlinePortalStaffId,
                        new LoaiSanId(loaisanId),
                        timeRange));
        if (payments != null && created.status() == TrangThaiLichDat.CHO_COC) {
            if (created.requiredDeposit().amount().signum() > 0) {
                payments.createIntent(created.lichdatId().value(), created.requiredDeposit());
            } else {
                final LichDat lichdat = lichdatRepository.findById(created.lichdatId()).orElseThrow(this::notFound);
                lichdat.confirmDeposit(Money.zero());
                lichdatRepository.save(lichdat);
            }
        }
        final CustomerBookingResult result = decorate(bookingQueries.findOwned(owner, created.lichdatId().value())
                .orElseThrow(this::notFound));
        if (!TrangThaiLichDat.CHO_COC.name().equals(result.status())) {
            notify(CustomerBookingNotification.Type.CREATED, account, result);
        }
        return result;
    }

    @Override
    public List<CustomerBookingResult> listMine(final UUID accountId) {
        return bookingQueries.listByKhachHang(requireUsableAccount(accountId).getKhachHangId()).stream()
                .map(this::decorate)
                .toList();
    }

    @Override
    public CustomerBookingResult getMine(final UUID accountId, final UUID lichdatId) {
        return getOwned(requireUsableAccount(accountId), lichdatId);
    }

    @Override
    public CustomerBookingResult cancelMine(final UUID accountId, final UUID lichdatId, final String reason) {
        final CustomerAccount account = requireUsableAccount(accountId);
        final LichDat lichdat = loadOwnedForUpdate(account, lichdatId);
        // Đơn chưa cọc thì hủy lúc nào cũng được (chưa thu tiền); đơn đã cọc phải hủy trước giờ chơi một khoảng.
        if (!lichdat.isAwaitingDeposit()
                && LocalDateTime.now(clock).isAfter(lichdat.getTimeRange().startTime().minus(cancelCutoff))) {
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
        final LichDat lichdat = loadOwnedForUpdate(account, lichdatId);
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

    @Override
    public CustomerDepositResult depositOf(final UUID accountId, final UUID lichdatId) {
        final CustomerAccount account = requireUsableAccount(accountId);
        final LichDat lichdat = loadOwned(account, lichdatId);
        final CustomerBookingResult booking = getOwned(account, lichdatId);
        final Optional<PaymentIntentResult> intent =
                payments == null ? Optional.empty() : payments.findLatestByLichDat(lichdatId);
        final boolean awaiting = lichdat.isAwaitingDeposit();
        final boolean payable = awaiting && intent.map(i -> i.status() == PaymentIntentStatus.PENDING).orElse(false);
        return new CustomerDepositResult(lichdatId,
                booking.lichdatCode(),
                booking.status(),
                intent.map(PaymentIntentResult::amount).orElse(lichdat.getDepositAmount().amount()),
                intent.map(i -> i.status().name()).orElse(awaiting ? "UNAVAILABLE" : "NONE"),
                payable ? intent.get().qrPayload() : null,
                booking.depositDueAt(),
                payable && paymentSimulationEnabled);
    }

    @Override
    public CustomerBookingResult simulateDepositPayment(final UUID accountId, final UUID lichdatId) {
        if (!paymentSimulationEnabled || payments == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Payment simulation is disabled");
        }
        final CustomerAccount account = requireUsableAccount(accountId);
        final LichDat lichdat = loadOwnedForUpdate(account, lichdatId);
        if (!lichdat.isAwaitingDeposit()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "This booking is not awaiting a deposit");
        }
        final CustomerBookingResult current = getOwned(account, lichdatId);
        if (current.depositDueAt() != null && LocalDateTime.now(clock).isAfter(current.depositDueAt())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "The deposit deadline has passed");
        }
        final PaymentIntentResult intent = payments.findLatestByLichDat(lichdatId)
                .filter(i -> i.status() == PaymentIntentStatus.PENDING)
                .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR, "No pending deposit payment"));
        // Đúng việc webhook của ngân hàng sẽ làm: xác nhận intent bằng secret của chính nó.
        payments.confirmIntent(intent.id(), intent.webhookSecret());
        final CustomerBookingResult result = getOwned(account, lichdatId);
        notify(CustomerBookingNotification.Type.CREATED, account, result);
        return result;
    }

    private CustomerBookingResult decorate(final CustomerBookingResult booking) {
        if (TrangThaiLichDat.CHO_COC.name().equals(booking.status()) && booking.createdAt() != null) {
            return booking.withDepositDueAt(booking.createdAt().plus(depositTimeout));
        }
        return booking;
    }

    private CustomerAccount requireUsableAccount(final UUID accountId) {
        return accounts.findById(accountId).filter(CustomerAccount::isUsable)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "Customer account is not active"));
    }

    /**
     * Đơn chưa cọc vẫn giữ khung giờ, nên giới hạn số đơn để một khách không chiếm hết sân.
     */
    private void ensureUnpaidQuota(final UUID accountId, final KhachHangId owner) {
        accounts.lockForBooking(accountId);
        final long unpaid = bookingQueries.listByKhachHang(owner).stream()
                .filter(booking -> TrangThaiLichDat.CHO_COC.name().equals(booking.status()))
                .count();
        if (unpaid >= MAX_UNPAID_BOOKINGS) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "At most " + MAX_UNPAID_BOOKINGS + " unpaid bookings are allowed at a time");
        }
    }

    private LichDat loadOwned(final CustomerAccount account, final UUID lichdatId) {
        return requireOwned(account, lichdatRepository.findById(new LichDatId(lichdatId)));
    }

    /**
     * Dùng cho thao tác sửa đơn: khóa dòng trước khi kiểm trạng thái.
     */
    private LichDat loadOwnedForUpdate(final CustomerAccount account, final UUID lichdatId) {
        return requireOwned(account, lichdatRepository.findByIdForUpdate(new LichDatId(lichdatId)));
    }

    private LichDat requireOwned(final CustomerAccount account, final Optional<LichDat> found) {
        return found
                .filter(lichdat -> demo.idor() || lichdat.isOwnedBy(account.getKhachHangId()))
                .orElseThrow(this::notFound);
    }

    private CustomerBookingResult getOwned(final CustomerAccount account, final UUID lichdatId) {
        return decorate(bookingQueries.findOwned(ownerFor(account, lichdatId), lichdatId).orElseThrow(this::notFound));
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
