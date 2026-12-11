package com.badmintonhub.application.lichdat.command;

import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;

/**
 * @param awaitingOnlineDeposit {@code true} cho đơn khách đặt online: tạo ở trạng thái CHO_COC, tiền cọc thu sau qua
 *                              QR. {@code false} (quầy): phải thu đủ cọc tối thiểu ngay khi tạo đơn.
 */
public record CreateLichDatCommand(KhachHangId khachhangId, NhanVienId nhanvienId, LoaiSanId loaisanId,
                                   TimeRange timeRange, Money depositAmount, PhuongThuc depositPhuongThuc,
                                   String depositTransactionCode, boolean awaitingOnlineDeposit) {

    public CreateLichDatCommand(final KhachHangId khachhangId,
                                final NhanVienId nhanvienId,
                                final LoaiSanId loaisanId,
                                final TimeRange timeRange,
                                final Money depositAmount,
                                final PhuongThuc depositPhuongThuc,
                                final String depositTransactionCode) {
        this(khachhangId, nhanvienId, loaisanId, timeRange, depositAmount, depositPhuongThuc, depositTransactionCode,
                false);
    }

    public static CreateLichDatCommand onlineAwaitingDeposit(final KhachHangId khachhangId,
                                                             final NhanVienId nhanvienId,
                                                             final LoaiSanId loaisanId,
                                                             final TimeRange timeRange) {
        return new CreateLichDatCommand(khachhangId, nhanvienId, loaisanId, timeRange, Money.zero(),
                PhuongThuc.CHUYEN_KHOAN, null, true);
    }

    public CreateLichDatCommand(final KhachHangId khachhangId,
                                final NhanVienId nhanvienId,
                                final LoaiSanId loaisanId,
                                final TimeRange timeRange,
                                final Money depositAmount) {
        this(khachhangId, nhanvienId, loaisanId, timeRange, depositAmount, PhuongThuc.TIEN_MAT, null, false);
    }

    public CreateLichDatCommand {
        if (nhanvienId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "NhanVien id must not be null");
        }

        if (loaisanId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "LoaiSan id must not be null");
        }

        if (timeRange == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "LichDat time range must not be null");
        }

        if (depositAmount == null) {
            depositAmount = Money.zero();
        }

        if (depositPhuongThuc == null) {
            depositPhuongThuc = PhuongThuc.TIEN_MAT;
        }
    }
}


