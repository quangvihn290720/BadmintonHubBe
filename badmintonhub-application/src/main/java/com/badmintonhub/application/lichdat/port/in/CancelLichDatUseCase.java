package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.command.CancelLichDatCommand;
import com.badmintonhub.application.lichdat.result.CancelLichDatResult;

public interface CancelLichDatUseCase {
    CancelLichDatResult cancelLichDat(CancelLichDatCommand command);
}

