package com.badmintonhub.application.khachhang.port.out;

import com.badmintonhub.application.khachhang.result.KhachHangVipResult;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.shared.Money;

import java.util.Optional;

public interface KhachHangVipRepository {

    Optional<KhachHangVipResult> findByKhachHangId(KhachHangId khachhangId);

    KhachHangVipResult accumulateAfterCheckout(KhachHangId khachhangId, Money paidAmount);
}
