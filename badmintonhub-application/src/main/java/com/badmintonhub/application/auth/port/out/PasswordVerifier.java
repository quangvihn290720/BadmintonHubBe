package com.badmintonhub.application.auth.port.out;

public interface PasswordVerifier {

    boolean matches(String rawPassword, String passwordHash);
}
