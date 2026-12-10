package com.badmintonhub.application.auth.port.out;

import java.time.Duration;
import java.util.UUID;

/**
 * Danh sách phiên đăng nhập đã bị thu hồi (logout, phát hiện refresh token bị dùng lại...). Access token mang claim
 * {@code sid} = id phiên; token của phiên bị thu hồi bị từ chối dù chưa hết hạn. Chỉ cần nhớ mỗi phiên trong thời gian
 * sống của access token, sau đó mọi access token của phiên đó đã tự hết hạn.
 */
public interface RevokedSessionStore {

    void revoke(UUID sessionId, Duration ttl);

    boolean isRevoked(UUID sessionId);
}
