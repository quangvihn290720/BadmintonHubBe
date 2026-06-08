package com.badmintonhub.application.lichdat.port.out;

import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;

public interface LichDatSlotLockPort {

    boolean acquire(LoaiSanId loaisanId, TimeRange timeRange);

    void release(LoaiSanId loaisanId, TimeRange timeRange);
}

