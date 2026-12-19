package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.lichdat.command.AddChiTietDichVuCommand;
import com.badmintonhub.application.lichdat.command.ApplyKhuyenMaiCommand;
import com.badmintonhub.application.lichdat.command.CancelLichDatCommand;
import com.badmintonhub.application.lichdat.command.CheckInLichDatCommand;
import com.badmintonhub.application.lichdat.command.CheckOutLichDatCommand;
import com.badmintonhub.application.lichdat.command.CreateLichDatCommand;
import com.badmintonhub.application.lichdat.command.RescheduleLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.AddChiTietDichVuUseCase;
import com.badmintonhub.application.lichdat.port.in.ApplyKhuyenMaiUseCase;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckOutLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.RescheduleLichDatUseCase;
import com.badmintonhub.application.lichdat.result.AddChiTietDichVuResult;
import com.badmintonhub.application.lichdat.result.ApplyKhuyenMaiResult;
import com.badmintonhub.application.lichdat.result.TrangThaiLichDatResult;
import com.badmintonhub.application.lichdat.result.CancelLichDatResult;
import com.badmintonhub.application.lichdat.result.CheckOutLichDatResult;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.application.lichdat.result.RescheduleLichDatResult;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.dichvu.DichVuId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lichdats")
public class LichDatController {

    private final CreateLichDatUseCase createLichDatUseCase;
    private final CheckInLichDatUseCase checkInLichDatUseCase;
    private final AddChiTietDichVuUseCase addChiTietDichVuUseCase;
    private final CheckOutLichDatUseCase checkOutLichDatUseCase;
    private final ApplyKhuyenMaiUseCase applyKhuyenMaiUseCase;
    private final CancelLichDatUseCase cancelLichDatUseCase;
    private final RescheduleLichDatUseCase rescheduleLichDatUseCase;

    public LichDatController(final CreateLichDatUseCase createLichDatUseCase,
                             final CheckInLichDatUseCase checkInLichDatUseCase,
                             final AddChiTietDichVuUseCase addChiTietDichVuUseCase,
                             final CheckOutLichDatUseCase checkOutLichDatUseCase,
                             final ApplyKhuyenMaiUseCase applyKhuyenMaiUseCase,
                             final CancelLichDatUseCase cancelLichDatUseCase,
                             final RescheduleLichDatUseCase rescheduleLichDatUseCase) {
        this.createLichDatUseCase = createLichDatUseCase;
        this.checkInLichDatUseCase = checkInLichDatUseCase;
        this.addChiTietDichVuUseCase = addChiTietDichVuUseCase;
        this.checkOutLichDatUseCase = checkOutLichDatUseCase;
        this.applyKhuyenMaiUseCase = applyKhuyenMaiUseCase;
        this.cancelLichDatUseCase = cancelLichDatUseCase;
        this.rescheduleLichDatUseCase = rescheduleLichDatUseCase;
    }

    @PostMapping
    public ApiResponse<CreateLichDatResponse> createLichDat(@Valid @RequestBody final CreateLichDatRequest request,
                                                            final Principal principal) {
        final CreateLichDatResult result = createLichDatUseCase.createLichDat(toCommand(request, principal));
        return ApiResponse.success(new CreateLichDatResponse(result.lichdatId().value(),
                result.lichdatCode(),
                result.status()));
    }

    @PostMapping("/{lichdatId}/check-in")
    public ApiResponse<TrangThaiLichDatResponse> checkInLichDat(@PathVariable final UUID lichdatId,
                                                                final Principal principal) {
        final TrangThaiLichDatResult result =
                checkInLichDatUseCase.checkIn(new CheckInLichDatCommand(new LichDatId(lichdatId),
                        currentNhanVienId(principal)));
        return ApiResponse.success(new TrangThaiLichDatResponse(result.lichdatId().value(),
                result.lichdatCode(),
                result.status()));
    }

    @PostMapping("/{lichdatId}/service-items")
    public ApiResponse<AddChiTietDichVuResponse> addDichVu(@PathVariable final UUID lichdatId,
                                                           @Valid @RequestBody final AddChiTietDichVuRequest request,
                                                           final Principal principal) {
        final AddChiTietDichVuResult result =
                addChiTietDichVuUseCase.addDichVu(new AddChiTietDichVuCommand(new LichDatId(lichdatId),
                        currentNhanVienId(principal),
                        new DichVuId(request.dichVuId()),
                        request.quantity(),
                        request.note()));
        return ApiResponse.success(new AddChiTietDichVuResponse(result.lichdatId().value(),
                result.dichVuId().value(),
                result.quantity(),
                result.unitPrice().amount(),
                result.lineTotal().amount(),
                result.updatedLichDatServiceAmount().amount()));
    }

    @PostMapping("/{lichdatId}/check-out")
    public ApiResponse<CheckOutLichDatResponse> checkOutLichDat(@PathVariable final UUID lichdatId,
                                                                @Valid @RequestBody final CheckOutLichDatRequest request,
                                                                final Principal principal) {
        final CheckOutLichDatResult result =
                checkOutLichDatUseCase.checkOut(new CheckOutLichDatCommand(new LichDatId(lichdatId),
                        currentNhanVienId(principal),
                        request.actualEndTime(),
                        thanhtoanMethodOrCash(request.thanhtoanMethod()),
                        request.transactionCode(),
                        request.overtimeAmount() == null ? Money.zero() : Money.of(request.overtimeAmount())));
        return ApiResponse.success(new CheckOutLichDatResponse(result.lichdatId().value(),
                result.lichdatCode(),
                result.status(),
                result.loaisanAmount().amount(),
                result.overtimeAmount().amount(),
                result.serviceAmount().amount(),
                result.discountAmount().amount(),
                result.depositAmount().amount(),
                result.finalAmount().amount(),
                result.thanhtoanId() == null ? null : result.thanhtoanId().value()));
    }

    @PostMapping("/{lichdatId}/khuyenmai")
    public ApiResponse<ApplyKhuyenMaiResponse> applyKhuyenMai(@PathVariable final UUID lichdatId,
                                                              @Valid @RequestBody final ApplyKhuyenMaiRequest request,
                                                              final Principal principal) {
        final ApplyKhuyenMaiResult result =
                applyKhuyenMaiUseCase.applyKhuyenMai(new ApplyKhuyenMaiCommand(new LichDatId(lichdatId),
                        currentNhanVienId(principal),
                        request.khuyenmaiCode()));
        return ApiResponse.success(new ApplyKhuyenMaiResponse(result.lichdatId().value(),
                result.khuyenmaiCode(),
                result.discountAmount().amount(),
                result.status()));
    }

    @PostMapping("/{lichdatId}/cancel")
    public ApiResponse<CancelLichDatResponse> cancelLichDat(@PathVariable final UUID lichdatId,
                                                            @Valid @RequestBody final CancelLichDatRequest request,
                                                            final Principal principal) {
        final CancelLichDatResult result =
                cancelLichDatUseCase.cancelLichDat(new CancelLichDatCommand(new LichDatId(lichdatId),
                        currentNhanVienId(principal),
                        request.reason(),
                        request.refundAmount() == null ? Money.zero() : Money.of(request.refundAmount()),
                        thanhtoanMethodOrCash(request.refundPhuongThuc()),
                        request.transactionCode()));
        return ApiResponse.success(new CancelLichDatResponse(result.lichdatId().value(),
                result.lichdatCode(),
                result.status(),
                result.cancelledReason(),
                result.refundAmount().amount(),
                result.refundThanhToanId() == null ? null : result.refundThanhToanId().value()));
    }

    @PutMapping("/{lichdatId}/schedule")
    public ApiResponse<RescheduleLichDatResponse> rescheduleLichDat(@PathVariable final UUID lichdatId,
                                                                    @Valid @RequestBody final RescheduleLichDatRequest request,
                                                                    final Principal principal) {
        final RescheduleLichDatResult result =
                rescheduleLichDatUseCase.reschedule(new RescheduleLichDatCommand(new LichDatId(lichdatId),
                        currentNhanVienId(principal),
                        new LoaiSanId(request.loaisanId()),
                        new TimeRange(request.startTime(), request.endTime())));
        return ApiResponse.success(new RescheduleLichDatResponse(result.lichdatId().value(),
                result.lichdatCode(),
                result.loaisanId().value(),
                result.timeRange().startTime(),
                result.timeRange().endTime(),
                result.status()));
    }

    private CreateLichDatCommand toCommand(final CreateLichDatRequest request, final Principal principal) {
        return new CreateLichDatCommand(request.khachhangId() == null ? null : new KhachHangId(request.khachhangId()),
                currentNhanVienId(principal),
                new LoaiSanId(request.loaisanId()),
                new TimeRange(request.startTime(), request.endTime()),
                request.depositAmount() == null ? Money.zero() : Money.of(request.depositAmount()),
                thanhtoanMethodOrCash(request.depositPhuongThuc()),
                request.depositTransactionCode());
    }

    private NhanVienId currentNhanVienId(final Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Authenticated nhanvien is required");
        }
        return new NhanVienId(UUID.fromString(principal.getName()));
    }

    private PhuongThuc thanhtoanMethodOrCash(final String value) {
        if (value == null || value.isBlank()) {
            return PhuongThuc.TIEN_MAT;
        }
        try {
            return PhuongThuc.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Payment method is invalid");
        }
    }
}


