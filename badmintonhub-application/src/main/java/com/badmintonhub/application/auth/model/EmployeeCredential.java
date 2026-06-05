package com.badmintonhub.application.auth.model;

import com.badmintonhub.domain.employee.EmployeeStatus;
import com.badmintonhub.domain.employee.Role;
import java.util.UUID;

public record EmployeeCredential(UUID id, String username, String passwordHash, Role role,
                                 EmployeeStatus status) {

  public boolean isActive() {
    return EmployeeStatus.ACTIVE == status;
  }
}
