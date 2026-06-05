package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.EmployeeCredential;
import com.badmintonhub.application.auth.service.AccessToken;

public interface AccessTokenGenerator {

    AccessToken generate(EmployeeCredential employee);
}
