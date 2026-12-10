package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.service.AccessToken;

import java.util.UUID;

public interface AccessTokenGenerator {

    /**
     * @param sessionId id phiên đăng nhập (family của refresh token), ghi vào claim {@code sid} để logout thu hồi được
     *                  cả access token; {@code null} nếu token không gắn với phiên nào.
     */
    AccessToken generate(TokenSubject subject, UUID sessionId);

    default AccessToken generate(final TokenSubject subject) {
        return generate(subject, null);
    }

    default AccessToken generate(final NhanVienCredential nhanvien) {
        return generate(TokenSubject.staff(nhanvien));
    }
}
