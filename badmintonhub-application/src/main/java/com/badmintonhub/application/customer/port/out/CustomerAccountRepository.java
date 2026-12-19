package com.badmintonhub.application.customer.port.out;

import com.badmintonhub.application.customer.result.CustomerAccountSummary;
import com.badmintonhub.domain.khachhang.KhachHangId;
import com.badmintonhub.domain.taikhoan.CustomerAccount;
import com.badmintonhub.domain.taikhoan.EmailAddress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerAccountRepository {

    Optional<CustomerAccount> findByEmail(EmailAddress email);

    Optional<CustomerAccount> findById(UUID accountId);

    /**
     * Khóa dòng tài khoản tới hết transaction, để các lần đặt sân cùng lúc của một khách được đếm lần lượt.
     */
    void lockForBooking(UUID accountId);

    boolean emailOrPhoneTaken(EmailAddress email, String phoneNumber);

    /**
     * Tạo hồ sơ khách hàng (bảng khachhangs) gắn với tài khoản tự đăng ký.
     */
    KhachHangId createKhachHang(String fullName, String phoneNumber, EmailAddress email);

    void insert(CustomerAccount account);

    void markEmailVerified(CustomerAccount account);

    List<CustomerAccountSummary> listAccounts();
}
