package com.badmintonhub.adapter.out.persistence.payment;

import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.payment.PaymentIntentStatus;
import com.badmintonhub.application.payment.port.out.PaymentGatewayPort;
import com.badmintonhub.application.payment.result.PaymentIntentResult;
import com.badmintonhub.application.thanhtoan.port.out.ThanhToanRepository;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.thanhtoan.LoaiGiaoDich;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.thanhtoan.ThanhToan;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
class MockQrPaymentGatewayAdapter implements PaymentGatewayPort {

    private final PaymentIntentJpaRepository paymentIntentJpaRepository;
    private final LichDatRepository lichdatRepository;
    private final ThanhToanRepository thanhtoanRepository;
    private final LichDatEventPublisher lichdatEventPublisher;

    MockQrPaymentGatewayAdapter(
            final PaymentIntentJpaRepository paymentIntentJpaRepository,
            final LichDatRepository lichdatRepository,
            final ThanhToanRepository thanhtoanRepository,
            final LichDatEventPublisher lichdatEventPublisher
    ) {
        this.paymentIntentJpaRepository = paymentIntentJpaRepository;
        this.lichdatRepository = lichdatRepository;
        this.thanhtoanRepository = thanhtoanRepository;
        this.lichdatEventPublisher = lichdatEventPublisher;
    }

    @Override
    public PaymentIntentResult createIntent(final UUID lichdatId, final Money amount) {
        final LichDat lichdat = lichdatRepository.findById(new LichDatId(lichdatId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "LichDat not found"));

        final UUID intentId = UUID.randomUUID();
        final String webhookSecret = UUID.randomUUID().toString().replace("-", "");
        final String qrPayload = "MOCK-QR|%s|%s|%s".formatted(intentId, lichdatId, amount.amount());

        final PaymentIntentJpaEntity entity = new PaymentIntentJpaEntity();
        entity.setId(intentId);
        entity.setLichdatId(lichdatId);
        entity.setAmount(amount.amount());
        entity.setStatus(PaymentIntentStatus.PENDING);
        entity.setQrPayload(qrPayload);
        entity.setWebhookSecret(webhookSecret);
        entity.setCreatedAt(LocalDateTime.now());
        paymentIntentJpaRepository.save(entity);

        return toResult(entity);
    }

    @Override
    public PaymentIntentResult getStatus(final UUID intentId) {
        return paymentIntentJpaRepository.findById(intentId)
                .map(this::toResult)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Payment intent not found"));
    }

    @Override
    public PaymentIntentResult confirmIntent(final UUID intentId, final String webhookSecret) {
        final PaymentIntentJpaEntity entity = paymentIntentJpaRepository.findById(intentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Payment intent not found"));

        if (webhookSecret == null || !java.security.MessageDigest.isEqual(entity.getWebhookSecret()
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8),
                webhookSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid payment webhook secret");
        }
        if (entity.getStatus() == PaymentIntentStatus.CONFIRMED) {
            return toResult(entity);
        }
        if (entity.getStatus() != PaymentIntentStatus.PENDING) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Payment intent cannot be confirmed");
        }

        // Khóa đơn trước khi đổi trạng thái intent: hủy/hết hạn và xác nhận cọc cùng lúc phải lần lượt.
        final LichDat lichdat = lichdatRepository.findByIdForUpdate(new LichDatId(entity.getLichdatId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "LichDat not found"));

        entity.setStatus(PaymentIntentStatus.CONFIRMED);
        entity.setConfirmedAt(LocalDateTime.now());
        paymentIntentJpaRepository.save(entity);

        if (!thanhtoanRepository.existsSuccessfulByLichDatIdAndType(lichdat.getId(), LoaiGiaoDich.DAT_COC)) {
            final ThanhToan thanhtoan = thanhtoanRepository.save(ThanhToan.success(
                    lichdat.getId(),
                    lichdat.getNhanVienId(),
                    LoaiGiaoDich.DAT_COC,
                    PhuongThuc.CHUYEN_KHOAN,
                    Money.of(entity.getAmount()),
                    "MOCK-QR-" + intentId));
            lichdat.confirmDeposit(Money.of(entity.getAmount()));
            lichdatRepository.save(lichdat);
            lichdatEventPublisher.publishThanhToanCreated(thanhtoan);
        }

        return toResult(entity);
    }

    @Override
    public Optional<PaymentIntentResult> findLatestByLichDat(final UUID lichdatId) {
        return paymentIntentJpaRepository.findFirstByLichdatIdOrderByCreatedAtDesc(lichdatId).map(this::toResult);
    }

    @Override
    public void expirePendingByLichDat(final UUID lichdatId) {
        for (final PaymentIntentJpaEntity entity : paymentIntentJpaRepository.findByLichdatIdAndStatus(lichdatId,
                PaymentIntentStatus.PENDING)) {
            entity.setStatus(PaymentIntentStatus.EXPIRED);
            paymentIntentJpaRepository.save(entity);
        }
    }

    private PaymentIntentResult toResult(final PaymentIntentJpaEntity entity) {
        return new PaymentIntentResult(
                entity.getId(),
                entity.getLichdatId(),
                entity.getAmount(),
                entity.getStatus(),
                entity.getQrPayload(),
                entity.getWebhookSecret(),
                entity.getCreatedAt(),
                entity.getConfirmedAt()
        );
    }
}
