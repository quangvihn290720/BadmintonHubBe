package com.badmintonhub.application.khachhang.result;

import java.math.BigDecimal;
import java.util.UUID;

public record KhachHangVipResult(UUID khachhangId, int diemTichLuy, String loaiThe, BigDecimal tongTienDaChi) {
}
