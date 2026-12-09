package com.badmintonhub.application.admin.port.in;

import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.admin.result.AdminKhuyenMaiResult;
import com.badmintonhub.application.admin.result.AdminDichVuResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AdminManagementUseCase {

    AdminLoaiSanResult createLoaiSan(UUID actorId,
                                     String code,
                                     BigDecimal basePricePerHour,
                                     String locationNote,
                                     String status);

    AdminLoaiSanResult updateLoaiSan(UUID actorId,
                                     UUID loaisanId,
                                     String code,
                                     BigDecimal basePricePerHour,
                                     String locationNote,
                                     String status);

    AdminLoaiSanResult updateTrangThaiVanHanh(UUID actorId, UUID loaisanId, String status);

    List<AdminLoaiSanResult> listLoaiSans();

    AdminDichVuResult createDichVu(UUID actorId,
                                   String name,
                                   String type,
                                   BigDecimal price,
                                   int stockQuantity,
                                   String status);

    AdminDichVuResult updateDichVu(UUID actorId,
                                   UUID dichVuId,
                                   String name,
                                   String type,
                                   BigDecimal price,
                                   int stockQuantity,
                                   String status);

    AdminDichVuResult adjustDichVuStock(UUID actorId, UUID dichVuId, int adjustment, String reason);

    AdminDichVuResult updateTrangThaiDichVu(UUID actorId, UUID dichVuId, String status);

    List<AdminDichVuResult> listDichVus();

    AdminKhuyenMaiResult createKhuyenMai(UUID actorId,
                                         String code,
                                         String loaiGiamGia,
                                         BigDecimal discountValue,
                                         int remainingQuantity,
                                         LocalDateTime expiredAt,
                                         String status);

    AdminKhuyenMaiResult updateKhuyenMai(UUID actorId,
                                         UUID khuyenmaiId,
                                         String code,
                                         String loaiGiamGia,
                                         BigDecimal discountValue,
                                         int remainingQuantity,
                                         LocalDateTime expiredAt,
                                         String status);

    AdminKhuyenMaiResult updateTrangThaiKhuyenMai(UUID actorId, UUID khuyenmaiId, String status);

    List<AdminKhuyenMaiResult> listKhuyenMais();

    AdminNhanVienResult createNhanVien(UUID actorId,
                                       String fullName,
                                       String username,
                                       String password,
                                       String role,
                                       String status);

    AdminNhanVienResult updateTrangThaiNhanVien(UUID actorId, UUID nhanvienId, String status);

    AdminNhanVienResult updateNhanVienVaiTro(UUID actorId, UUID nhanvienId, String role);

    List<AdminNhanVienResult> listNhanViens();
}


