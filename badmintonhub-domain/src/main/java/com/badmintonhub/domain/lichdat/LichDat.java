package com.badmintonhub.domain.lichdat;

import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.khuyenmai.KhuyenMaiId;
import com.badmintonhub.domain.lichdat.state.LichDatState;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class LichDat {

    private final LichDatId id;
    private final String lichdatCode;
    private final KhachHangId khachhangId;
    private final NhanVienId nhanvienId;
    private final LoaiSanId loaisanId;
    private final TimeRange timeRange;

    private LocalDateTime actualEndTime;
    private Money depositAmount;
    private Money loaisanAmount;
    private Money overtimeAmount;
    private Money serviceAmount;
    private Money discountAmount;
    private Money finalAmount;
    private KhuyenMaiId khuyenmaiId;
    private UUID khungGioId;
    private BigDecimal heSoGiaSnapshot;
    private TrangThaiLichDat status;
    private String cancelledReason;

    private LichDat(final LichDatId id, final String lichdatCode, final KhachHangId khachhangId,
                    final NhanVienId nhanvienId, final LoaiSanId loaisanId, final TimeRange timeRange) {
        this.id = Objects.requireNonNull(id);
        this.lichdatCode = validateLichDatCode(lichdatCode);
        this.khachhangId = khachhangId;
        this.nhanvienId = Objects.requireNonNull(nhanvienId);
        this.loaisanId = Objects.requireNonNull(loaisanId);
        this.timeRange = Objects.requireNonNull(timeRange);

        this.depositAmount = Money.zero();
        this.loaisanAmount = Money.zero();
        this.overtimeAmount = Money.zero();
        this.serviceAmount = Money.zero();
        this.discountAmount = Money.zero();
        this.finalAmount = Money.zero();
        this.heSoGiaSnapshot = BigDecimal.ONE;
        this.status = TrangThaiLichDat.DA_COC;
    }

    public static LichDat create(final String lichdatCode, final KhachHangId khachhangId,
                                 final NhanVienId nhanvienId, final LoaiSanId loaisanId, final TimeRange timeRange) {
        return new LichDat(LichDatId.newId(), lichdatCode, khachhangId, nhanvienId, loaisanId, timeRange);
    }

    /**
     * Đơn đặt online: giữ chỗ ở trạng thái {@link TrangThaiLichDat#CHO_COC} cho tới khi tiền cọc được xác nhận.
     */
    public static LichDat createAwaitingDeposit(final String lichdatCode, final KhachHangId khachhangId,
                                                final NhanVienId nhanvienId, final LoaiSanId loaisanId,
                                                final TimeRange timeRange) {
        final LichDat lichdat = create(lichdatCode, khachhangId, nhanvienId, loaisanId, timeRange);
        lichdat.status = TrangThaiLichDat.CHO_COC;
        return lichdat;
    }

    public boolean isAwaitingDeposit() {
        return status == TrangThaiLichDat.CHO_COC;
    }

    public static LichDat restore(final LichDatId id,
                                  final String lichdatCode,
                                  final KhachHangId khachhangId,
                                  final NhanVienId nhanvienId,
                                  final LoaiSanId loaisanId,
                                  final TimeRange timeRange,
                                  final LocalDateTime actualEndTime,
                                  final Money depositAmount,
                                  final Money loaisanAmount,
                                  final Money overtimeAmount,
                                  final Money serviceAmount,
                                  final Money discountAmount,
                                  final Money finalAmount,
                                  final TrangThaiLichDat status,
                                  final String cancelledReason) {
        return restore(id, lichdatCode, khachhangId, nhanvienId, loaisanId, timeRange, actualEndTime,
                depositAmount, loaisanAmount, overtimeAmount, serviceAmount, discountAmount, finalAmount,
                status, cancelledReason, null, null, BigDecimal.ONE);
    }

    public static LichDat restore(final LichDatId id,
                                  final String lichdatCode,
                                  final KhachHangId khachhangId,
                                  final NhanVienId nhanvienId,
                                  final LoaiSanId loaisanId,
                                  final TimeRange timeRange,
                                  final LocalDateTime actualEndTime,
                                  final Money depositAmount,
                                  final Money loaisanAmount,
                                  final Money overtimeAmount,
                                  final Money serviceAmount,
                                  final Money discountAmount,
                                  final Money finalAmount,
                                  final TrangThaiLichDat status,
                                  final String cancelledReason,
                                  final KhuyenMaiId khuyenmaiId) {
        return restore(id, lichdatCode, khachhangId, nhanvienId, loaisanId, timeRange, actualEndTime,
                depositAmount, loaisanAmount, overtimeAmount, serviceAmount, discountAmount, finalAmount,
                status, cancelledReason, khuyenmaiId, null, BigDecimal.ONE);
    }

    public static LichDat restore(final LichDatId id,
                                  final String lichdatCode,
                                  final KhachHangId khachhangId,
                                  final NhanVienId nhanvienId,
                                  final LoaiSanId loaisanId,
                                  final TimeRange timeRange,
                                  final LocalDateTime actualEndTime,
                                  final Money depositAmount,
                                  final Money loaisanAmount,
                                  final Money overtimeAmount,
                                  final Money serviceAmount,
                                  final Money discountAmount,
                                  final Money finalAmount,
                                  final TrangThaiLichDat status,
                                  final String cancelledReason,
                                  final KhuyenMaiId khuyenmaiId,
                                  final UUID khungGioId,
                                  final BigDecimal heSoGiaSnapshot) {
        final LichDat lichdat = new LichDat(id, lichdatCode, khachhangId, nhanvienId, loaisanId,
                timeRange);
        lichdat.actualEndTime = actualEndTime;
        lichdat.depositAmount = Objects.requireNonNull(depositAmount);
        lichdat.loaisanAmount = Objects.requireNonNull(loaisanAmount);
        lichdat.overtimeAmount = Objects.requireNonNull(overtimeAmount);
        lichdat.serviceAmount = Objects.requireNonNull(serviceAmount);
        lichdat.discountAmount = Objects.requireNonNull(discountAmount);
        lichdat.finalAmount = Objects.requireNonNull(finalAmount);
        lichdat.status = Objects.requireNonNull(status);
        lichdat.cancelledReason = cancelledReason;
        lichdat.khuyenmaiId = khuyenmaiId;
        lichdat.khungGioId = khungGioId;
        lichdat.heSoGiaSnapshot = heSoGiaSnapshot == null ? BigDecimal.ONE : heSoGiaSnapshot;
        return lichdat;
    }

    public void assignKhungGio(final UUID khungGioId, final BigDecimal heSoGiaSnapshot) {
        this.khungGioId = khungGioId;
        this.heSoGiaSnapshot = heSoGiaSnapshot == null ? BigDecimal.ONE : heSoGiaSnapshot;
    }

    public void confirmDeposit(final Money depositAmount) {
        final TrangThaiLichDat next = state().confirmDeposit();
        this.depositAmount = Objects.requireNonNull(depositAmount);
        this.status = next;
    }

    public void checkIn() {
        this.status = state().checkIn();
    }

    public void addServiceAmount(final Money lineTotal) {
        state().ensureCanAddService();
        this.serviceAmount = serviceAmount.add(Objects.requireNonNull(lineTotal));
    }

    public void complete(final LocalDateTime actualEndTime, final Money loaisanAmount,
                         final Money overtimeAmount, final Money serviceAmount, final Money discountAmount) {
        final TrangThaiLichDat next = state().complete();
        this.actualEndTime = Objects.requireNonNull(actualEndTime);
        this.loaisanAmount = Objects.requireNonNull(loaisanAmount);
        this.overtimeAmount = Objects.requireNonNull(overtimeAmount);
        this.serviceAmount = Objects.requireNonNull(serviceAmount);
        this.discountAmount = Objects.requireNonNull(discountAmount);

        this.finalAmount = loaisanAmount.add(overtimeAmount).add(serviceAmount).subtract(discountAmount)
                .subtract(depositAmount);

        this.status = next;
    }

    public void applyKhuyenMai(final KhuyenMaiId khuyenmaiId, final Money discountAmount) {
        state().ensureCanApplyKhuyenMai();
        this.khuyenmaiId = Objects.requireNonNull(khuyenmaiId);
        this.discountAmount = Objects.requireNonNull(discountAmount);
    }

    public LichDat withSchedule(final LoaiSanId loaisanId, final TimeRange timeRange) {
        state().ensureCanReschedule();
        return LichDat.restore(id, lichdatCode, khachhangId, nhanvienId,
                Objects.requireNonNull(loaisanId), Objects.requireNonNull(timeRange),
                actualEndTime, depositAmount, loaisanAmount, overtimeAmount, serviceAmount,
                discountAmount, finalAmount, status, cancelledReason, khuyenmaiId, khungGioId, heSoGiaSnapshot);
    }

    public void cancel(final String reason) {
        final TrangThaiLichDat next = state().cancel();
        this.cancelledReason = reason;
        this.status = next;
    }

    /**
     * Trạng thái hiện tại dưới dạng đối tượng State (State pattern).
     */
    public LichDatState state() {
        return LichDatState.of(status);
    }

    /**
     * Kiểm tra quyền sở hữu (dùng cho chống IDOR ở tầng application).
     */
    public boolean isOwnedBy(final KhachHangId candidate) {
        return candidate != null && candidate.equals(khachhangId);
    }

    private String validateLichDatCode(final String lichdatCode) {
        if (lichdatCode == null || lichdatCode.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "LichDat code must not be blank");
        }
        if (lichdatCode.length() > 30) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "LichDat code must not exceed 30 characters");
        }

        return lichdatCode;
    }

    public LichDatId getId() {
        return id;
    }

    public String getLichDatCode() {
        return lichdatCode;
    }

    public KhachHangId getKhachHangId() {
        return khachhangId;
    }

    public NhanVienId getNhanVienId() {
        return nhanvienId;
    }

    public LoaiSanId getLoaiSanId() {
        return loaisanId;
    }

    public TimeRange getTimeRange() {
        return timeRange;
    }

    public LocalDateTime getActualEndTime() {
        return actualEndTime;
    }

    public Money getDepositAmount() {
        return depositAmount;
    }

    public Money getLoaiSanAmount() {
        return loaisanAmount;
    }

    public Money getOvertimeAmount() {
        return overtimeAmount;
    }

    public Money getServiceAmount() {
        return serviceAmount;
    }

    public Money getDiscountAmount() {
        return discountAmount;
    }

    public Money getFinalAmount() {
        return finalAmount;
    }

    public KhuyenMaiId getKhuyenMaiId() {
        return khuyenmaiId;
    }

    public TrangThaiLichDat getStatus() {
        return status;
    }

    public String getCancelledReason() {
        return cancelledReason;
    }

    public UUID getKhungGioId() {
        return khungGioId;
    }

    public BigDecimal getHeSoGiaSnapshot() {
        return heSoGiaSnapshot;
    }
}


