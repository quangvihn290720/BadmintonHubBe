package com.badmintonhub.application.lichdat.command;

import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;

public record CreateLichDatCommand(KhachHangId khachhangId, NhanVienId nhanvienId, LoaiSanId loaisanId,
                                   TimeRange timeRange, Money depositAmount, PhuongThuc depositPhuongThuc,
                                   String depositTransactionCode) {

    public CreateLichDatCommand(final KhachHangId khachhangId,
                                final NhanVienId nhanvienId,
                                final LoaiSanId loaisanId,
                                final TimeRange timeRange,
                                final Money depositAmount) {
        this(khachhangId, nhanvienId, loaisanId, timeRange, depositAmount, PhuongThuc.TIEN_MAT, null);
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


