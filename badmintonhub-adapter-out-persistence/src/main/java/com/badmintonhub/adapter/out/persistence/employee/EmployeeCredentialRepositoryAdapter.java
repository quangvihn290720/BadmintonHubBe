package com.badmintonhub.adapter.out.persistence.employee;

import com.badmintonhub.application.auth.model.EmployeeCredential;
import com.badmintonhub.application.auth.port.out.EmployeeCredentialRepository;
import com.badmintonhub.domain.employee.EmployeeStatus;
import com.badmintonhub.domain.employee.Role;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class EmployeeCredentialRepositoryAdapter implements EmployeeCredentialRepository {

    private final EmployeeJpaRepository repository;

    EmployeeCredentialRepositoryAdapter(final EmployeeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<EmployeeCredential> findByUsername(final String username) {
        return repository.findByUsername(username)
                .map(entity -> new EmployeeCredential(
                        entity.getId(),
                        entity.getUsername(),
                        entity.getPasswordHash(),
                        Role.valueOf(entity.getRole()),
                        EmployeeStatus.valueOf(entity.getStatus())
                ));
    }
}
