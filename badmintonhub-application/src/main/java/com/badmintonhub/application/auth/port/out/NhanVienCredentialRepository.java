package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.NhanVienCredential;

import java.util.Optional;

public interface NhanVienCredentialRepository {

    Optional<NhanVienCredential> findByUsername(String username);
}

