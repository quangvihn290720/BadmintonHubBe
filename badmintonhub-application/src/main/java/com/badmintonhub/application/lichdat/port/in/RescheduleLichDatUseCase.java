package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.command.RescheduleLichDatCommand;
import com.badmintonhub.application.lichdat.result.RescheduleLichDatResult;

public interface RescheduleLichDatUseCase {

    RescheduleLichDatResult reschedule(RescheduleLichDatCommand command);
}
