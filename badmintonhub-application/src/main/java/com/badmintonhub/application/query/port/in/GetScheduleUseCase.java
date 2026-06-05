package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.ScheduleBookingResult;

import java.time.LocalDate;
import java.util.List;

public interface GetScheduleUseCase {
    List<ScheduleBookingResult> getSchedule(LocalDate date);
}
