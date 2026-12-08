package com.badmintonhub.application.customer.port.in;

import com.badmintonhub.application.customer.result.CustomerBookingResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface CustomerBookingUseCase {

    CustomerBookingResult create(UUID accountId, UUID loaisanId, LocalDateTime startTime, LocalDateTime endTime);

    List<CustomerBookingResult> listMine(UUID accountId);

    CustomerBookingResult getMine(UUID accountId, UUID lichdatId);

    CustomerBookingResult cancelMine(UUID accountId, UUID lichdatId, String reason);

    CustomerBookingResult checkInMine(UUID accountId, UUID lichdatId);
}
