package com.badmintonhub.application.admin.port.out;

public interface PasswordHashPort {
    String hash(String rawPassword);
}
