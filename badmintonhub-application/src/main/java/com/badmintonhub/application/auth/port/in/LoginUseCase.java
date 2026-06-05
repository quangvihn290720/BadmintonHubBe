package com.badmintonhub.application.auth.port.in;

import com.badmintonhub.application.auth.service.LoginCommand;
import com.badmintonhub.application.auth.service.LoginResult;

public interface LoginUseCase {

    LoginResult login(LoginCommand command);
}
