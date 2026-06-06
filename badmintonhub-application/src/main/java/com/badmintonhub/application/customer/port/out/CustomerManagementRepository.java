package com.badmintonhub.application.customer.port.out;

import com.badmintonhub.application.customer.result.CustomerResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerManagementRepository {
    List<CustomerResult> listCustomers(String keyword);
    Optional<CustomerResult> findByPhone(String phoneNumber);
    CustomerResult createCustomer(String fullName, String phoneNumber, String email, String status);
    CustomerResult updateCustomer(UUID customerId, String fullName, String phoneNumber, String email, String status);
    CustomerResult updateCustomerStatus(UUID customerId, String status);
}
