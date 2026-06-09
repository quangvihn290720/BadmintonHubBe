package com.badmintonhub.application.lichdat.result;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.thanhtoan.ThanhToanId;
import com.badmintonhub.domain.shared.Money;

public record CheckOutLichDatResult(LichDatId lichdatId, String lichdatCode, TrangThaiLichDat status,
                                    Money loaisanAmount, Money overtimeAmount, Money serviceAmount,
                                    Money discountAmount, Money depositAmount, Money finalAmount,
                                    ThanhToanId thanhtoanId) {
}


