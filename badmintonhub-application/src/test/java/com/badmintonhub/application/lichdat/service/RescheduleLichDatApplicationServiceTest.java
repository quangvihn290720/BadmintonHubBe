package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.lichdat.command.RescheduleLichDatCommand;
import com.badmintonhub.application.lichdat.port.out.LichDatEventPublisher;
import com.badmintonhub.application.lichdat.port.out.LichDatRepository;
import com.badmintonhub.application.lichdat.port.out.LoaiSanAvailabilityPort;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.nhanvien.NhanVienId;
import com.badmintonhub.domain.shared.TimeRange;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RescheduleLichDatApplicationServiceTest {

    @Test
    void movingToPeakHoursUsesThePeakMultiplier() {
        final NhanVienId staff = new NhanVienId(UUID.randomUUID());
        final LoaiSanId court = new LoaiSanId(UUID.randomUUID());
        final LocalDateTime morning = LocalDateTime.of(2026, 12, 20, 8, 0);
        final LocalDateTime evening = LocalDateTime.of(2026, 12, 20, 19, 0);
        final LichDat booking =
                LichDat.create("BK-1", null, staff, court, new TimeRange(morning, morning.plusHours(1)));
        booking.assignKhungGio(UUID.randomUUID(), BigDecimal.ONE);
        final LichDatRepository repository = mock(LichDatRepository.class);
        final LoaiSanAvailabilityPort availability = mock(LoaiSanAvailabilityPort.class);
        final KhungGioPricingPort pricing = mock(KhungGioPricingPort.class);
        final UUID peak = UUID.randomUUID();
        when(availability.isLoaiSanAvailable(court)).thenReturn(true);
        when(repository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(repository.save(any(LichDat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(pricing.resolveAt(evening))
                .thenReturn(new KhungGioPricingPort.KhungGioSnapshot(peak, new BigDecimal("1.50")));

        new RescheduleLichDatApplicationService(repository, availability, mock(LichDatEventPublisher.class),
                new LichDatPricingCalculator(id -> null, pricing))
                .reschedule(new RescheduleLichDatCommand(booking.getId(), staff, court,
                        new TimeRange(evening, evening.plusHours(1))));

        final ArgumentCaptor<LichDat> saved = ArgumentCaptor.forClass(LichDat.class);
        verify(repository).save(saved.capture());
        assertEquals(new BigDecimal("1.50"), saved.getValue().getHeSoGiaSnapshot());
        assertEquals(peak, saved.getValue().getKhungGioId());
    }
}
