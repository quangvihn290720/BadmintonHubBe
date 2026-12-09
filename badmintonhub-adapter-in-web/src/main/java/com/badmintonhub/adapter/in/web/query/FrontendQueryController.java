package com.badmintonhub.adapter.in.web.query;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.query.port.in.GetLichDatDetailUseCase;
import com.badmintonhub.application.query.port.in.GetScheduleUseCase;
import com.badmintonhub.application.query.port.in.ListAvailableKhuyenMaisUseCase;
import com.badmintonhub.application.query.port.in.ListLoaiSansUseCase;
import com.badmintonhub.application.query.port.in.ListDichVusUseCase;
import com.badmintonhub.application.query.result.LichDatDetailResult;
import com.badmintonhub.application.query.result.LoaiSanSummaryResult;
import com.badmintonhub.application.query.result.KhuyenMaiSummaryResult;
import com.badmintonhub.application.query.result.ScheduleLichDatResult;
import com.badmintonhub.application.query.result.DichVuSummaryResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class FrontendQueryController {

    private final ListLoaiSansUseCase listLoaiSansUseCase;
    private final ListDichVusUseCase listDichVusUseCase;
    private final ListAvailableKhuyenMaisUseCase listAvailableKhuyenMaisUseCase;
    private final GetLichDatDetailUseCase getLichDatDetailUseCase;
    private final GetScheduleUseCase getScheduleUseCase;

    public FrontendQueryController(final ListLoaiSansUseCase listLoaiSansUseCase,
                                   final ListDichVusUseCase listDichVusUseCase,
                                   final ListAvailableKhuyenMaisUseCase listAvailableKhuyenMaisUseCase,
                                   final GetLichDatDetailUseCase getLichDatDetailUseCase,
                                   final GetScheduleUseCase getScheduleUseCase) {
        this.listLoaiSansUseCase = listLoaiSansUseCase;
        this.listDichVusUseCase = listDichVusUseCase;
        this.listAvailableKhuyenMaisUseCase = listAvailableKhuyenMaisUseCase;
        this.getLichDatDetailUseCase = getLichDatDetailUseCase;
        this.getScheduleUseCase = getScheduleUseCase;
    }

    @GetMapping("/loaisans")
    public ApiResponse<List<LoaiSanSummaryResult>> listLoaiSans() {
        return ApiResponse.success(listLoaiSansUseCase.listLoaiSans());
    }

    @GetMapping("/service-items")
    public ApiResponse<List<DichVuSummaryResult>> listDichVus() {
        return ApiResponse.success(listDichVusUseCase.listDichVus());
    }

    @GetMapping("/khuyenmais/available")
    public ApiResponse<List<KhuyenMaiSummaryResult>> listAvailableKhuyenMais() {
        return ApiResponse.success(listAvailableKhuyenMaisUseCase.listAvailableKhuyenMais());
    }

    @GetMapping("/lichdats/{lichdatId}")
    public ApiResponse<LichDatDetailResponse> getLichDatDetail(@PathVariable final UUID lichdatId) {
        return ApiResponse.success(toResponse(getLichDatDetailUseCase.getLichDatDetail(lichdatId)));
    }

    @GetMapping("/schedules")
    public ApiResponse<List<ScheduleLichDatResult>> getSchedule(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate date) {
        return ApiResponse.success(getScheduleUseCase.getSchedule(date));
    }

    private LichDatDetailResponse toResponse(final LichDatDetailResult result) {
        return new LichDatDetailResponse(result.id(),
                result.lichdatCode(),
                result.khachhangId(),
                result.nhanvienId(),
                result.loaisanId(),
                result.khuyenmaiId(),
                result.startTime(),
                result.endTime(),
                result.actualEndTime(),
                result.depositAmount(),
                result.loaisanAmount(),
                result.overtimeAmount(),
                result.serviceAmount(),
                result.discountAmount(),
                result.finalAmount(),
                result.status(),
                result.cancelledReason(),
                result.dichVus(),
                result.thanhtoans());
    }
}

