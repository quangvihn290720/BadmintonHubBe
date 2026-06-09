package com.badmintonhub.application.khachhang.port.out;

import com.badmintonhub.domain.khachhang.KhachHangId;

import java.util.Optional;

public interface KhachHangStatusPort {

    Optional<String> findStatusById(KhachHangId khachhangId);
}
