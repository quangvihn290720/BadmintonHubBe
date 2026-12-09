package com.badmintonhub.adapter.in.web.thanhtoan;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.thanhtoan.port.in.ListThanhToansUseCase;
import com.badmintonhub.application.thanhtoan.result.ThanhToanSummaryResult;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/thanhtoans")
public class ThanhToanController {

    private final ListThanhToansUseCase listThanhToansUseCase;

    public ThanhToanController(final ListThanhToansUseCase listThanhToansUseCase) {
        this.listThanhToansUseCase = listThanhToansUseCase;
    }

    @GetMapping
    public ApiResponse<List<ThanhToanSummaryResult>> listThanhToans(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate date,
                                                                    @RequestParam(required = false) final UUID lichdatId) {
        if (date != null && lichdatId != null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Provide either date or lichdatId, not both");
        }
        if (date == null && lichdatId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Either date or lichdatId is required");
        }
        if (date != null) {
            return ApiResponse.success(listThanhToansUseCase.listByDate(date));
        }
        return ApiResponse.success(listThanhToansUseCase.listByLichDatId(lichdatId));
    }
}
