package com.badmintonhub.application.shared;

/**
 * Công tắc bật lại các lỗ hổng đã được vá, CHỈ dùng cho stack demo "trước khi vá" của môn bảo mật
 * ({@code deploy/docker-compose.demo.yml}). Mặc định mọi công tắc đều tắt; ứng dụng từ chối khởi động nếu bật bất kỳ
 * công tắc nào mà không chạy trên database demo (xem {@code DemoVulnerabilityGuard}).
 *
 * @param bruteForce          đăng nhập khách không có khóa sau nhiều lần sai (rate limit đăng nhập nới qua cấu hình)
 * @param lockoutPerAccount   khóa đăng nhập theo riêng tài khoản: kẻ tấn công khóa được tài khoản của người khác
 * @param tokenAfterLogout    access token vẫn dùng được sau khi đăng xuất
 * @param idor                khách xem, hủy, check-in được đơn đặt sân của người khác
 * @param massAssignment      khách gửi kèm khachhangId trong body để đặt sân dưới tên người khác
 * @param brokenAccessControl token khách gọi được API dành cho nhân viên
 * @param weakBrowserSecurity CORS chấp nhận mọi origin và API không gửi các header bảo mật
 */
public record DemoVulnerabilities(boolean bruteForce,
                                  boolean lockoutPerAccount,
                                  boolean tokenAfterLogout,
                                  boolean idor,
                                  boolean massAssignment,
                                  boolean brokenAccessControl,
                                  boolean weakBrowserSecurity) {

    public static final DemoVulnerabilities NONE =
            new DemoVulnerabilities(false, false, false, false, false, false, false);

    public boolean anyEnabled() {
        return bruteForce || lockoutPerAccount || tokenAfterLogout || idor || massAssignment || brokenAccessControl
                || weakBrowserSecurity;
    }
}
