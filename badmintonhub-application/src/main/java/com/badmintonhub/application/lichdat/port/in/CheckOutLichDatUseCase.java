package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.command.CheckOutLichDatCommand;
import com.badmintonhub.application.lichdat.result.CheckOutLichDatResult;

public interface CheckOutLichDatUseCase {

    CheckOutLichDatResult checkOut(CheckOutLichDatCommand command);
}

