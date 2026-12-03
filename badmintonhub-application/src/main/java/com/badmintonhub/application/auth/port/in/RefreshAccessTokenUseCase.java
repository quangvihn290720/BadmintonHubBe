package com.badmintonhub.application.auth.port.in;

import com.badmintonhub.application.auth.service.LoginResult;
import com.badmintonhub.application.auth.service.RefreshAccessTokenCommand;

public interface RefreshAccessTokenUseCase {

    LoginResult refresh(RefreshAccessTokenCommand command);
}
