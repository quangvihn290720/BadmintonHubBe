package com.badmintonhub.application.auth.service;

public record LoginCommand(String username, String password, String clientIp) {
}
