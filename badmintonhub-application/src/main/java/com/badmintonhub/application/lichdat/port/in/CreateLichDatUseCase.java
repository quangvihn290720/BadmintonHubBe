package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.command.CreateLichDatCommand;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;

public interface CreateLichDatUseCase {
    CreateLichDatResult createLichDat(CreateLichDatCommand command);
}

