package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.lichdat.command.RescheduleLichDatCommand;
import com.badmintonhub.application.lichdat.port.in.RescheduleLichDatUseCase;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.port.out.LoaiSanAvailabilityPort;
import com.badmintonhub.application.lichdat.result.RescheduleLichDatResult;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.util.Objects;

public class RescheduleLichDatApplicationService implements RescheduleLichDatUseCase {

    private final LichDatRepository lichdatRepository;
    private final LoaiSanAvailabilityPort loaisanAvailabilityPort;
    private final LichDatEventPublisher lichdatEventPublisher;
    private final LichDatPricingCalculator pricingCalculator;

    public RescheduleLichDatApplicationService(final LichDatRepository lichdatRepository,
                                               final LoaiSanAvailabilityPort loaisanAvailabilityPort,
                                               final LichDatEventPublisher lichdatEventPublisher,
                                               final LichDatPricingCalculator pricingCalculator) {
        this.lichdatRepository = Objects.requireNonNull(lichdatRepository);
        this.loaisanAvailabilityPort = Objects.requireNonNull(loaisanAvailabilityPort);
        this.lichdatEventPublisher = Objects.requireNonNull(lichdatEventPublisher);
        this.pricingCalculator = Objects.requireNonNull(pricingCalculator);
    }

    @Override
    public RescheduleLichDatResult reschedule(final RescheduleLichDatCommand command) {
        Objects.requireNonNull(command);

        if (!loaisanAvailabilityPort.isLoaiSanAvailable(command.loaisanId())) {
            throw new BusinessException(ErrorCode.COURT_UNSAN_SONG, "LoaiSan is unavailable");
        }

        final LichDat lichdat = lichdatRepository.findByIdForUpdate(command.lichdatId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "LichDat not found"));

        if (lichdatRepository.existsOverlappingLichDatExcluding(command.loaisanId(),
                command.timeRange(),
                command.lichdatId())) {
            throw new BusinessException(ErrorCode.BOOKING_TIME_CONFLICT,
                    "This loaisan already has a lichdat in the selected time range");
        }

        final LichDat rescheduled = lichdat.withSchedule(command.loaisanId(), command.timeRange());
        // Giờ mới có thể thuộc khung giá khác (ví dụ chuyển sang giờ cao điểm).
        final KhungGioPricingPort.KhungGioSnapshot khungGio =
                pricingCalculator.resolveKhungGioForCreate(command.timeRange().startTime());
        rescheduled.assignKhungGio(khungGio.khungGioId(), khungGio.heSoGia());
        final LichDat savedLichDat = lichdatRepository.save(rescheduled);
        lichdatEventPublisher.publishLichDatRescheduled(savedLichDat);

        return new RescheduleLichDatResult(savedLichDat.getId(),
                savedLichDat.getLichDatCode(),
                savedLichDat.getLoaiSanId(),
                savedLichDat.getTimeRange(),
                savedLichDat.getStatus());
    }
}
