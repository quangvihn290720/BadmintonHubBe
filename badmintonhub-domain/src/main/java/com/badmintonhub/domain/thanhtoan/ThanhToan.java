package com.badmintonhub.domain.thanhtoan;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.time.LocalDateTime;
import java.util.Objects;

public class ThanhToan {

    private final ThanhToanId id;
    private final LichDatId lichdatId;
    private final NhanVienId nhanvienId;
    private final LoaiGiaoDich type;
    private final PhuongThuc method;
    private final Money amount;
    private final String transactionCode;
    private final TrangThaiThanhToan status;
    private final LocalDateTime paidAt;

    private ThanhToan(
            final ThanhToanId id,
            final LichDatId lichdatId,
            final NhanVienId nhanvienId,
            final LoaiGiaoDich type,
            final PhuongThuc method,
            final Money amount,
            final String transactionCode,
            final TrangThaiThanhToan status,
            final LocalDateTime paidAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.lichdatId = Objects.requireNonNull(lichdatId);
        this.nhanvienId = Objects.requireNonNull(nhanvienId);
        this.type = Objects.requireNonNull(type);
        this.method = Objects.requireNonNull(method);
        this.amount = validatePositive(amount);
        this.transactionCode = transactionCode;
        this.status = Objects.requireNonNull(status);
        this.paidAt = Objects.requireNonNull(paidAt);
    }

    public static ThanhToan success(
            final LichDatId lichdatId,
            final NhanVienId nhanvienId,
            final LoaiGiaoDich type,
            final PhuongThuc method,
            final Money amount,
            final String transactionCode
    ) {
        return new ThanhToan(ThanhToanId.newId(),
                lichdatId,
                nhanvienId,
                type,
                method,
                amount,
                transactionCode,
                TrangThaiThanhToan.SUCCESS,
                LocalDateTime.now());
    }

    public static ThanhToan restore(
            final ThanhToanId id,
            final LichDatId lichdatId,
            final NhanVienId nhanvienId,
            final LoaiGiaoDich type,
            final PhuongThuc method,
            final Money amount,
            final String transactionCode,
            final TrangThaiThanhToan status,
            final LocalDateTime paidAt
    ) {
        return new ThanhToan(id, lichdatId, nhanvienId, type, method, amount, transactionCode, status, paidAt);
    }

    private Money validatePositive(final Money amount) {
        if (amount == null || amount.amount().signum() <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "ThanhToan amount must be positive");
        }
        return amount;
    }

    public ThanhToanId getId() {
        return id;
    }

    public LichDatId getLichDatId() {
        return lichdatId;
    }

    public NhanVienId getNhanVienId() {
        return nhanvienId;
    }

    public LoaiGiaoDich getType() {
        return type;
    }

    public PhuongThuc getMethod() {
        return method;
    }

    public Money getAmount() {
        return amount;
    }

    public String getTransactionCode() {
        return transactionCode;
    }

    public TrangThaiThanhToan getStatus() {
        return status;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}


