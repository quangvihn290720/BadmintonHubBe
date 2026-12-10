package com.badmintonhub.application.admin.port.out;

import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.admin.result.AdminKhuyenMaiResult;
import com.badmintonhub.application.admin.result.AdminDichVuResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdminManagementRepository {

    boolean loaisanCodeExists(String code, UUID excludedId);

    AdminLoaiSanResult insertLoaiSan(UUID id,
                                     String code,
                                     BigDecimal basePricePerHour,
                                     String locationNote,
                                     String status);

    Optional<AdminLoaiSanResult> updateLoaiSan(UUID id,
                                               String code,
                                               BigDecimal basePricePerHour,
                                               String locationNote,
                                               String status);

    Optional<AdminLoaiSanResult> updateTrangThaiVanHanh(UUID id, String status);

    List<AdminLoaiSanResult> listLoaiSans();

    AdminDichVuResult insertDichVu(UUID id,
                                   String name,
                                   String type,
                                   BigDecimal price,
                                   int stockQuantity,
                                   String status);

    Optional<AdminDichVuResult> updateDichVu(UUID id,
                                             String name,
                                             String type,
                                             BigDecimal price,
                                             int stockQuantity,
                                             String status);

    Optional<AdminDichVuResult> adjustDichVuStock(UUID id, int adjustment);

    Optional<AdminDichVuResult> updateTrangThaiDichVu(UUID id, String status);

    List<AdminDichVuResult> listDichVus();

    boolean khuyenmaiCodeExists(String code, UUID excludedId);

    AdminKhuyenMaiResult insertKhuyenMai(UUID id,
                                         String code,
                                         String loaiGiamGia,
                                         BigDecimal discountValue,
                                         int remainingQuantity,
                                         LocalDateTime expiredAt,
                                         String status);

    Optional<AdminKhuyenMaiResult> updateKhuyenMai(UUID id,
                                                   String code,
                                                   String loaiGiamGia,
                                                   BigDecimal discountValue,
                                                   int remainingQuantity,
                                                   LocalDateTime expiredAt,
                                                   String status);

    Optional<AdminKhuyenMaiResult> updateTrangThaiKhuyenMai(UUID id, String status);

    List<AdminKhuyenMaiResult> listKhuyenMais();

    boolean usernameExists(String username);

    AdminNhanVienResult insertNhanVien(UUID id,
                                       String fullName,
                                       String username,
                                       String passwordHash,
                                       String role,
                                       String status);

    Optional<AdminNhanVienResult> findNhanVien(UUID id);

    /**
     * Returns the ids of the active ADMIN accounts and locks those rows until the
     * transaction ends, so two concurrent demotions cannot both count the other admin.
     */
    List<UUID> lockActiveAdminIds();

    Optional<AdminNhanVienResult> updateTrangThaiNhanVien(UUID id, String status);

    Optional<AdminNhanVienResult> updateNhanVienVaiTro(UUID id, String role);

    List<AdminNhanVienResult> listNhanViens();
}


