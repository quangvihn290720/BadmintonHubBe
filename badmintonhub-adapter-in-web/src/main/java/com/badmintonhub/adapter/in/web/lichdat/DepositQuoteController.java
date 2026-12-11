package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.lichdat.port.in.QuoteDepositUseCase;
import com.badmintonhub.application.lichdat.result.DepositQuoteResult;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Báo giá tiền cọc tối thiểu cho một khung giờ. Quầy và khách cùng dùng một nguồn số liệu với backend, nên số FE hiển
 * thị đúng bằng số backend sẽ kiểm khi tạo đơn.
 */
@RestController
public class DepositQuoteController {

    private final QuoteDepositUseCase quoteDepositUseCase;

    public DepositQuoteController(final QuoteDepositUseCase quoteDepositUseCase) {
        this.quoteDepositUseCase = quoteDepositUseCase;
    }

    @GetMapping({"/api/v1/lichdats/deposit-quote", "/api/v1/customer/deposit-quote"})
    public ApiResponse<DepositQuoteResult> quote(@RequestParam final UUID loaisanId,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) final LocalDateTime startTime,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) final LocalDateTime endTime) {
        return ApiResponse.success(quoteDepositUseCase.quoteDeposit(new LoaiSanId(loaisanId),
                new TimeRange(startTime, endTime)));
    }
}
