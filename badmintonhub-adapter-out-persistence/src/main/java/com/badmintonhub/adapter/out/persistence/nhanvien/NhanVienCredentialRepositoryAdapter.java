package com.badmintonhub.adapter.out.persistence.nhanvien;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.domain.nhanvien.TrangThaiNhanVien;
import com.badmintonhub.domain.nhanvien.VaiTro;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class NhanVienCredentialRepositoryAdapter implements NhanVienCredentialRepository {

    private final NhanVienJpaRepository repository;

    NhanVienCredentialRepositoryAdapter(final NhanVienJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<NhanVienCredential> findByUsername(final String username) {
        return repository.findByUsername(username).map(NhanVienCredentialRepositoryAdapter::toCredential);
    }

    @Override
    public Optional<NhanVienCredential> findById(final UUID id) {
        return repository.findById(id).map(NhanVienCredentialRepositoryAdapter::toCredential);
    }

    private static NhanVienCredential toCredential(final NhanVienJpaEntity entity) {
        return new NhanVienCredential(
                entity.getId(),
                entity.getUsername(),
                entity.getPasswordHash(),
                VaiTro.valueOf(entity.getVaiTro()),
                TrangThaiNhanVien.valueOf(entity.getStatus())
        );
    }
}
