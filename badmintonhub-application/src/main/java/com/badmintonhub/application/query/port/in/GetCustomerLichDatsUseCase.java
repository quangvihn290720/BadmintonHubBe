package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.ScheduleLichDatResult;

import java.util.List;
import java.util.UUID;

public interface GetCustomerLichDatsUseCase {
    List<ScheduleLichDatResult> getLichDatsByKhachHang(UUID khachhangId);
}
