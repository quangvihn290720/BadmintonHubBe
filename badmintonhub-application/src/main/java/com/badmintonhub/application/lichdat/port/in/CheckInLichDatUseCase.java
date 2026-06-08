package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.command.CheckInLichDatCommand;
import com.badmintonhub.application.lichdat.result.TrangThaiLichDatResult;

public interface CheckInLichDatUseCase {

    TrangThaiLichDatResult checkIn(CheckInLichDatCommand command);
}


