package com.badmintonhub.application.admin.service;

import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.admin.result.AdminServiceItemResult;
import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.domain.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminManagementApplicationServiceTest {

    private final AdminManagementRepository repository = mock(AdminManagementRepository.class);
    private final PasswordHashPort passwordHashPort = mock(PasswordHashPort.class);
    private final AuditLogPort auditLogPort = mock(AuditLogPort.class);
    private final AdminManagementApplicationService service =
            new AdminManagementApplicationService(repository, passwordHashPort, auditLogPort);

    @Test
    void duplicateCourtCodeReturnsValidationError() {
        when(repository.courtCodeExists("A01", null)).thenReturn(true);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createCourt(UUID.randomUUID(), "a01", BigDecimal.valueOf(100000),
                        "front", "AVAILABLE"));

        assertEquals("Court code already exists", exception.getMessage());
    }

    @Test
    void stockAdjustmentCannotGoNegative() {
        final UUID itemId = UUID.randomUUID();
        when(repository.adjustServiceItemStock(itemId, -10)).thenReturn(Optional.empty());

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.adjustServiceItemStock(UUID.randomUUID(), itemId, -10, "correction"));

        assertEquals("Stock cannot go negative", exception.getMessage());
    }

    @Test
    void adminCanCreateEmployeeWithHashedPasswordAndNoHashInResult() {
        final UUID actorId = UUID.randomUUID();
        when(repository.usernameExists("newcashier")).thenReturn(false);
        when(passwordHashPort.hash("secret")).thenReturn("$2a$hash");
        when(repository.insertEmployee(any(), eq("New Cashier"), eq("newcashier"), eq("$2a$hash"),
                eq("CASHIER"), eq("ACTIVE"))).thenReturn(new AdminEmployeeResult(
                UUID.randomUUID(), "New Cashier", "newcashier", "CASHIER", "ACTIVE"));

        final AdminEmployeeResult result = service.createEmployee(actorId, "New Cashier", "newcashier",
                "secret", "CASHIER", "ACTIVE");

        assertEquals("newcashier", result.username());
        assertFalse(result.toString().contains("$2a$hash"));
        assertFalse(result.toString().contains("secret"));
        verify(passwordHashPort).hash("secret");
    }

    @Test
    void duplicatePromotionCodeReturnsValidationError() {
        when(repository.promotionCodeExists("PROMO", null)).thenReturn(true);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createPromotion(UUID.randomUUID(), "promo", "PERCENTAGE",
                        BigDecimal.TEN, 1, java.time.LocalDateTime.now().plusDays(1), "ACTIVE"));

        assertEquals("Promotion code already exists", exception.getMessage());
    }

    @Test
    void managerCanCreateServiceItemWhenStockIsNonNegative() {
        final UUID id = UUID.randomUUID();
        when(repository.insertServiceItem(any(), eq("Water"), eq("DRINK"), eq(BigDecimal.TEN), eq(5),
                eq("ACTIVE"))).thenReturn(new AdminServiceItemResult(id, "Water", "DRINK", BigDecimal.TEN,
                5, "ACTIVE"));

        final AdminServiceItemResult result = service.createServiceItem(UUID.randomUUID(), "Water", "DRINK",
                BigDecimal.TEN, 5, "ACTIVE");

        assertEquals(5, result.stockQuantity());
    }

    @Test
    void auditValueIsJsonForAdminChanges() {
        final UUID id = UUID.randomUUID();
        final UUID actorId = UUID.randomUUID();
        when(repository.insertCourt(any(), eq("A10"), eq(BigDecimal.valueOf(100000)), eq("front"),
                eq("AVAILABLE"))).thenReturn(new AdminCourtResult(id, "A10", BigDecimal.valueOf(100000),
                "front", "AVAILABLE"));

        service.createCourt(actorId, "A10", BigDecimal.valueOf(100000), "front", "AVAILABLE");

        verify(auditLogPort).record(eq(actorId), eq("ADMIN_COURT_CREATED"), eq("COURT"), eq(id),
                org.mockito.ArgumentMatchers.startsWith("{\"value\":\""));
    }
}
