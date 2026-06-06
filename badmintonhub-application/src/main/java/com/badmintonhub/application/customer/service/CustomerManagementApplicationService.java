package com.badmintonhub.application.customer.service;

import com.badmintonhub.application.customer.port.in.CustomerManagementUseCase;
import com.badmintonhub.application.customer.port.out.CustomerManagementRepository;
import com.badmintonhub.application.customer.result.CustomerResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class CustomerManagementApplicationService implements CustomerManagementUseCase {

    private final CustomerManagementRepository repository;

    public CustomerManagementApplicationService(final CustomerManagementRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<CustomerResult> listCustomers(final String keyword) {
        return repository.listCustomers(keyword);
    }

    @Override
    public Optional<CustomerResult> findByPhone(final String phoneNumber) {
        return repository.findByPhone(phoneNumber);
    }

    @Override
    public CustomerResult createCustomer(final String fullName, final String phoneNumber, final String email,
                                         final String status) {
        return repository.createCustomer(fullName, phoneNumber, email, normalizeStatus(status));
    }

    @Override
    public CustomerResult updateCustomer(final UUID customerId, final String fullName, final String phoneNumber,
                                         final String email, final String status) {
        return repository.updateCustomer(customerId, fullName, phoneNumber, email, normalizeStatus(status));
    }

    @Override
    public CustomerResult updateCustomerStatus(final UUID customerId, final String status) {
        return repository.updateCustomerStatus(customerId, normalizeStatus(status));
    }

    private String normalizeStatus(final String status) {
        return status == null || status.isBlank() ? "ACTIVE" : status.trim().toUpperCase();
    }
}
