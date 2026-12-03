package com.badmintonhub.application.auth.port.in;

import com.badmintonhub.application.auth.service.LogoutCommand;

public interface LogoutUseCase {

    void logout(LogoutCommand command);
}
