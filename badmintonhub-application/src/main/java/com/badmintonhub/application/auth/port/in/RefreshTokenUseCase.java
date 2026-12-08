package com.badmintonhub.application.auth.port.in;

import com.badmintonhub.application.auth.service.TokenPair;

public interface RefreshTokenUseCase {

    TokenPair refresh(String rawRefreshToken);

    void logout(String rawRefreshToken);
}
