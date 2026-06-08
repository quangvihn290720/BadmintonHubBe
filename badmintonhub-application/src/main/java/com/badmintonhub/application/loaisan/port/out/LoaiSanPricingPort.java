package com.badmintonhub.application.loaisan.port.out;

import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.Money;

public interface LoaiSanPricingPort {

    Money basePricePerHour(LoaiSanId loaisanId);
}

