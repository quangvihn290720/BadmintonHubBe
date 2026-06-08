package com.badmintonhub.application.lichdat.port.in;

import com.badmintonhub.application.lichdat.command.AddChiTietDichVuCommand;
import com.badmintonhub.application.lichdat.result.AddChiTietDichVuResult;

public interface AddChiTietDichVuUseCase {

    AddChiTietDichVuResult addDichVu(AddChiTietDichVuCommand command);
}

