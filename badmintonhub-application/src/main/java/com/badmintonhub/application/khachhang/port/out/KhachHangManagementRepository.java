package com.badmintonhub.application.khachhang.port.out;

import com.badmintonhub.application.khachhang.result.KhachHangResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KhachHangManagementRepository {
    List<KhachHangResult> listKhachHangs(String keyword);

    Optional<KhachHangResult> findByPhone(String phoneNumber);

    KhachHangResult createKhachHang(String fullName, String phoneNumber, String email, String status);

    KhachHangResult updateKhachHang(UUID khachhangId, String fullName, String phoneNumber, String email, String status);

    KhachHangResult updateKhachHangStatus(UUID khachhangId, String status);

    KhachHangResult blacklistKhachHang(UUID khachhangId, String reason);

    KhachHangResult activateKhachHang(UUID khachhangId);
}

