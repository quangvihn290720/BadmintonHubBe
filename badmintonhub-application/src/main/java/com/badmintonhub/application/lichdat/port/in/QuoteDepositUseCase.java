package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.result.DepositQuoteResult;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;

/**
 * Báo giá tiền sân dự tính và tiền cọc tối thiểu cho một khung giờ, để quầy và khách thấy đúng con số backend sẽ kiểm.
 */
public interface QuoteDepositUseCase {
    DepositQuoteResult quoteDeposit(LoaiSanId loaisanId, TimeRange timeRange);
}
