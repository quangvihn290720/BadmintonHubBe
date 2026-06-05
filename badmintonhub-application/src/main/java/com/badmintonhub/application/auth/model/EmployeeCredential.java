package com.badmintonhub.application.auth.model;

import java.util.UUID;

public record EmployeeCredential(UUID id, String username, String passwordHash, String role,
                                 String status) {

  public boolean isActive() {
    return "ACTIVE".equals(status);
  }
}
