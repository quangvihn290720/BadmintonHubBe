package com.badmintonhub.application.khuyenmai.port.out;

import com.badmintonhub.domain.khuyenmai.KhuyenMai;
import com.badmintonhub.domain.khuyenmai.KhuyenMaiId;

import java.util.Optional;

public interface KhuyenMaiRepository {
    Optional<KhuyenMai> findByCode(String code);

    boolean consumeIfAvailable(KhuyenMaiId khuyenmaiId);
}

