package com.badmintonhub.application.customer.port.out;

import com.badmintonhub.application.customer.result.CustomerBookingResult;
import com.badmintonhub.application.customer.result.OccupiedSlotResult;
import com.badmintonhub.domain.khachhang.KhachHangId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Mọi truy vấn đều bị ràng buộc bởi khachhangId của chủ token -> không thể đọc đơn của người khác.
 */
public interface CustomerBookingQueryPort {

    List<CustomerBookingResult> listByKhachHang(KhachHangId khachhangId);

    Optional<CustomerBookingResult> findOwned(KhachHangId khachhangId, UUID lichdatId);

    /**
     * Các khung giờ đang bị giữ (DA_COC/DANG_CHOI) trong ngày, chỉ gồm sân và thời gian.
     */
    List<OccupiedSlotResult> occupiedSlots(LocalDate date);
}
