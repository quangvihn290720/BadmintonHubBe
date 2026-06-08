package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.command.ApplyKhuyenMaiCommand;
import com.badmintonhub.application.lichdat.result.ApplyKhuyenMaiResult;

public interface ApplyKhuyenMaiUseCase {
    ApplyKhuyenMaiResult applyKhuyenMai(ApplyKhuyenMaiCommand command);
}

