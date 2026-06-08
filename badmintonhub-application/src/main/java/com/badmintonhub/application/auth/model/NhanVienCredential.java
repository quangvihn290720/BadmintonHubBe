package com.badmintonhub.application.auth.model;

import com.badmintonhub.domain.nhanvien.TrangThaiNhanVien;
import com.badmintonhub.domain.nhanvien.VaiTro;
import java.util.UUID;

public record NhanVienCredential(UUID id, String username, String passwordHash, VaiTro role,
                                 TrangThaiNhanVien status) {

  public boolean isActive() {
    return TrangThaiNhanVien.ACTIVE == status;
  }
}


