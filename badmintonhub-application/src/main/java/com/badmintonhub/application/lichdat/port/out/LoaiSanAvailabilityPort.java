package com.badmintonhub.application.lichdat.port.out;

import com.badmintonhub.domain.loaisan.LoaiSanId;

public interface LoaiSanAvailabilityPort {

    boolean isLoaiSanAvailable(LoaiSanId loaisanId);
}

