package com.badmintonhub.application.admin.port.out;

import java.util.UUID;

/**
 * Thu hồi mọi phiên đăng nhập của một nhân viên, để access token đã cấp hết dùng được ngay.
 */
public interface StaffSessionRevocationPort {

    void revokeStaffSessions(UUID nhanvienId);
}
