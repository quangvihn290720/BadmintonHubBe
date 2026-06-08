package com.badmintonhub.application.dichvu.port.out;

import com.badmintonhub.domain.dichvu.DichVu;
import com.badmintonhub.domain.dichvu.DichVuId;

import java.util.Optional;

public interface DichVuRepository {

    Optional<DichVu> findById(DichVuId dichVuId);

    boolean decreaseStockIfEnough(DichVuId dichVuId, int quantity);
}

