package com.badmintonhub.application.lichdat.result;

import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.shared.Money;

/**
 * @param requiredDeposit tiền cọc tối thiểu theo {@link com.badmintonhub.domain.lichdat.DepositPolicy}; với đơn online
 *                        đây là số tiền khách cần chuyển khoản để giữ chỗ.
 */
public record CreateLichDatResult(LichDatId lichdatId, String lichdatCode, TrangThaiLichDat status,
                                  Money estimatedAmount, Money requiredDeposit) {

    public CreateLichDatResult(final LichDatId lichdatId, final String lichdatCode, final TrangThaiLichDat status) {
        this(lichdatId, lichdatCode, status, Money.zero(), Money.zero());
    }
}


