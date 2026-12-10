package com.badmintonhub.application.customer.port.in;

import com.badmintonhub.application.auth.service.TokenPair;
import com.badmintonhub.application.customer.result.CustomerRegistrationResult;

public interface CustomerAuthUseCase {

    record RegisterCommand(String fullName, String email, String phoneNumber, String password) {
    }

    CustomerRegistrationResult register(RegisterCommand command);

    void verifyEmail(String rawToken);

    void resendVerification(String email);

    TokenPair login(String email, String password, String clientIp);
}
