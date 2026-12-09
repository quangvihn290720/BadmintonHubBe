package com.badmintonhub.application.khachhang.service;

import com.badmintonhub.application.khachhang.port.in.KhachHangManagementUseCase;
import com.badmintonhub.application.khachhang.port.out.KhachHangManagementRepository;
import com.badmintonhub.application.khachhang.result.KhachHangResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class KhachHangManagementApplicationService implements KhachHangManagementUseCase {

    private final KhachHangManagementRepository repository;

    public KhachHangManagementApplicationService(final KhachHangManagementRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<KhachHangResult> listKhachHangs(final String keyword) {
        return repository.listKhachHangs(keyword);
    }

    @Override
    public Optional<KhachHangResult> findByPhone(final String phoneNumber) {
        return repository.findByPhone(phoneNumber);
    }

    @Override
    public KhachHangResult createKhachHang(final String fullName,
                                           final String phoneNumber,
                                           final String email,
                                           final String status) {
        return repository.createKhachHang(fullName, phoneNumber, email, normalizeStatus(status));
    }

    @Override
    public KhachHangResult updateKhachHang(final UUID khachhangId,
                                           final String fullName,
                                           final String phoneNumber,
                                           final String email,
                                           final String status) {
        return repository.updateKhachHang(khachhangId, fullName, phoneNumber, email, normalizeStatus(status));
    }

    @Override
    public KhachHangResult updateKhachHangStatus(final UUID khachhangId, final String status) {
        return repository.updateKhachHangStatus(khachhangId, normalizeStatus(status));
    }

    @Override
    public KhachHangResult blacklistKhachHang(final UUID khachhangId, final String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Blacklist reason is required");
        }
        return repository.blacklistKhachHang(khachhangId, reason.trim());
    }

    @Override
    public KhachHangResult activateKhachHang(final UUID khachhangId) {
        return repository.activateKhachHang(khachhangId);
    }

    private String normalizeStatus(final String status) {
        return status == null || status.isBlank() ? "ACTIVE" : status.trim().toUpperCase();
    }
}

