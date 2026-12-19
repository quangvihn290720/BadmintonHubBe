package com.badmintonhub.application.customer.service;

import com.badmintonhub.application.customer.port.in.ExpireOverdueDepositsUseCase;
import com.badmintonhub.application.lichdat.command.CancelLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.payment.port.out.PaymentGatewayPort;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Đơn online ở CHO_COC quá {@code depositTimeout} mà chưa chuyển khoản cọc thì bị hủy để nhả khung giờ; intent thanh
 * toán còn treo chuyển sang EXPIRED nên mã QR cũ không xác nhận được nữa.
 */
public class OnlineDepositExpiryService implements ExpireOverdueDepositsUseCase {

    static final String EXPIRED_REASON = "Quá hạn chuyển khoản cọc";

    private final LichDatRepository lichdatRepository;
    private final CancelLichDatUseCase cancelLichDatUseCase;
    private final PaymentGatewayPort payments;
    private final NhanVienId onlinePortalStaffId;
    private final Duration depositTimeout;
    private final Clock clock;

    public OnlineDepositExpiryService(final LichDatRepository lichdatRepository,
                                      final CancelLichDatUseCase cancelLichDatUseCase,
                                      final PaymentGatewayPort payments,
                                      final NhanVienId onlinePortalStaffId,
                                      final Duration depositTimeout,
                                      final Clock clock) {
        this.lichdatRepository = Objects.requireNonNull(lichdatRepository);
        this.cancelLichDatUseCase = Objects.requireNonNull(cancelLichDatUseCase);
        this.payments = Objects.requireNonNull(payments);
        this.onlinePortalStaffId = Objects.requireNonNull(onlinePortalStaffId);
        this.depositTimeout = Objects.requireNonNull(depositTimeout);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public List<UUID> findOverdue() {
        final LocalDateTime cutoff = LocalDateTime.now(clock).minus(depositTimeout);
        return lichdatRepository.findAwaitingDepositCreatedBefore(cutoff).stream()
                .map(lichdat -> lichdat.getId().value())
                .toList();
    }

    @Override
    public boolean expire(final UUID lichdatId) {
        final LichDat lichdat = lichdatRepository.findByIdForUpdate(new LichDatId(lichdatId)).orElse(null);
        if (lichdat == null || !lichdat.isAwaitingDeposit()) {
            return false;
        }
        cancelLichDatUseCase.cancelLichDat(new CancelLichDatCommand(lichdat.getId(),
                onlinePortalStaffId,
                EXPIRED_REASON,
                Money.zero(),
                PhuongThuc.TIEN_MAT,
                null));
        payments.expirePendingByLichDat(lichdatId);
        return true;
    }
}
