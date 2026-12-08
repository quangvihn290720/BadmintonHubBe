package com.badmintonhub.application.customer.port.out;

import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.domain.khachhang.KhachHangId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Mọi truy vấn đều bị ràng buộc bởi khachhangId của chủ token -> không thể đọc đơn của người khác. */
public interface CustomerBookingQueryPort {

    List<CustomerBookingResult> listByKhachHang(KhachHangId khachhangId);

    Optional<CustomerBookingResult> findOwned(KhachHangId khachhangId, UUID lichdatId);
}
