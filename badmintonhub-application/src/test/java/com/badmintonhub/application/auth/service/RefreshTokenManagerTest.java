package com.badmintonhub.application.auth.service;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefreshTokenManagerTest {

    private static final Duration TTL = Duration.ofDays(7);
    private static final UUID NHANVIEN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final FakeRefreshTokenStore store = new FakeRefreshTokenStore();
    private final RefreshTokenManager manager = new RefreshTokenManager(store, TTL);

    @Test
    void issuedTokenIsRandomAndStoredOnlyAsItsHash() {
        final IssuedRefreshToken first = manager.issue(NHANVIEN_ID);
        final IssuedRefreshToken second = manager.issue(NHANVIEN_ID);

        assertNotEquals(first.value(), second.value());
        assertTrue(first.value().length() >= 43, "256-bit token encoded in base64url");
        assertEquals(TTL, first.expiresIn());
        assertFalse(store.tokensByHash.containsKey(first.value()), "raw token must never be stored");
        assertTrue(store.tokensByHash.containsKey(RefreshTokenManager.hash(first.value())));
        assertEquals(TTL, store.ttlByHash.get(RefreshTokenManager.hash(first.value())));
    }

    @Test
    void rotateReturnsNewTokenForSameNhanVien() {
        final IssuedRefreshToken original = manager.issue(NHANVIEN_ID);

        final RotatedRefreshToken rotated = manager.rotate(original.value());

        assertEquals(NHANVIEN_ID, rotated.nhanvienId());
        assertNotEquals(original.value(), rotated.next().value());
    }

    @Test
    void rotatedTokenCannotBeUsedAgain() {
        final IssuedRefreshToken original = manager.issue(NHANVIEN_ID);
        manager.rotate(original.value());

        final BusinessException exception = assertThrows(BusinessException.class, () -> manager.rotate(original.value()));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    @Test
    void reusingAnOldTokenRevokesTheWholeFamily() {
        final IssuedRefreshToken stolen = manager.issue(NHANVIEN_ID);
        final IssuedRefreshToken legitimateNext = manager.rotate(stolen.value()).next();

        assertThrows(BusinessException.class, () -> manager.rotate(stolen.value()));

        assertThrows(BusinessException.class, () -> manager.rotate(legitimateNext.value()));
    }

    @Test
    void unknownTokenIsRejected() {
        final BusinessException exception = assertThrows(BusinessException.class, () -> manager.rotate("not-a-real-token"));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    @Test
    void revokedTokenCannotBeRotated() {
        final IssuedRefreshToken token = manager.issue(NHANVIEN_ID);

        manager.revoke(token.value());

        assertThrows(BusinessException.class, () -> manager.rotate(token.value()));
    }

    @Test
    void revokingOneLoginKeepsOtherLoginsAlive() {
        final IssuedRefreshToken phone = manager.issue(NHANVIEN_ID);
        final IssuedRefreshToken laptop = manager.issue(NHANVIEN_ID);

        manager.revoke(phone.value());

        assertEquals(NHANVIEN_ID, manager.rotate(laptop.value()).nhanvienId());
    }

    @Test
    void revokingUnknownTokenIsIgnored() {
        manager.revoke("not-a-real-token");
    }
}
