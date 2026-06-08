package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.ScheduleLichDatResult;

import java.time.LocalDate;
import java.util.List;

public interface GetScheduleUseCase {
    List<ScheduleLichDatResult> getSchedule(LocalDate date);
}

