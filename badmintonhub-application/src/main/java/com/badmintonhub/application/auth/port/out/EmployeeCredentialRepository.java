package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.EmployeeCredential;

import java.util.Optional;

public interface EmployeeCredentialRepository {

    Optional<EmployeeCredential> findByUsername(String username);
}
