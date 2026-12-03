package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.NhanVienCredential;

import java.util.Optional;
import java.util.UUID;

public interface NhanVienCredentialRepository {

    Optional<NhanVienCredential> findByUsername(String username);

    Optional<NhanVienCredential> findById(UUID id);
}

