package com.badmintonhub.application.admin.service;

import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.admin.result.AdminDichVuResult;
import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.domain.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AdminManagementApplicationServiceTest {

    private final AdminManagementRepository repository = mock(AdminManagementRepository.class);
    private final PasswordHashPort passwordHashPort = mock(PasswordHashPort.class);
    private final AuditLogPort auditLogPort = mock(AuditLogPort.class);
    private final List<UUID> revokedStaff = new ArrayList<>();
    private final AdminManagementApplicationService service =
            new AdminManagementApplicationService(repository, passwordHashPort, auditLogPort, revokedStaff::add);

    @Test
    void duplicateLoaiSanCodeReturnsValidationError() {
        when(repository.loaisanCodeExists("A01", null)).thenReturn(true);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createLoaiSan(UUID.randomUUID(), "a01", BigDecimal.valueOf(100000), "front", "SAN_SONG"));

        assertEquals("LoaiSan code already exists", exception.getMessage());
    }

    @Test
    void stockAdjustmentCannotGoNegative() {
        final UUID itemId = UUID.randomUUID();
        when(repository.adjustDichVuStock(itemId, -10)).thenReturn(Optional.empty());

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.adjustDichVuStock(UUID.randomUUID(), itemId, -10, "correction"));

        assertEquals("Stock cannot go negative", exception.getMessage());
    }

    @Test
    void adminCanCreateNhanVienWithHashedPasswordAndNoHashInResult() {
        final UUID actorId = UUID.randomUUID();
        when(repository.usernameExists("newcashier")).thenReturn(false);
        when(passwordHashPort.hash("Secret123")).thenReturn("$2a$hash");
        when(repository.insertNhanVien(any(),
                eq("New Cashier"),
                eq("newcashier"),
                eq("$2a$hash"),
                eq("THU_NGAN"),
                eq("ACTIVE"))).thenReturn(new AdminNhanVienResult(UUID.randomUUID(),
                "New Cashier",
                "newcashier",
                "THU_NGAN",
                "ACTIVE"));

        final AdminNhanVienResult result =
                service.createNhanVien(actorId, "New Cashier", "newcashier", "Secret123", "THU_NGAN", "ACTIVE");

        assertEquals("newcashier", result.username());
        assertFalse(result.toString().contains("$2a$hash"));
        assertFalse(result.toString().contains("Secret123"));
        verify(passwordHashPort).hash("Secret123");
    }

    @Test
    void duplicateKhuyenMaiCodeReturnsValidationError() {
        when(repository.khuyenmaiCodeExists("PROMO", null)).thenReturn(true);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createKhuyenMai(UUID.randomUUID(),
                        "promo",
                        "PERCENT",
                        BigDecimal.TEN,
                        1,
                        java.time.LocalDateTime.now().plusDays(1),
                        "ACTIVE"));

        assertEquals("KhuyenMai code already exists", exception.getMessage());
    }

    @Test
    void managerCanCreateDichVuWhenStockIsNonNegative() {
        final UUID id = UUID.randomUUID();
        when(repository.insertDichVu(any(),
                eq("Water"),
                eq("NUOC"),
                eq(BigDecimal.TEN),
                eq(5),
                eq("ACTIVE"))).thenReturn(new AdminDichVuResult(id, "Water", "NUOC", BigDecimal.TEN, 5, "ACTIVE"));

        final AdminDichVuResult result =
                service.createDichVu(UUID.randomUUID(), "Water", "NUOC", BigDecimal.TEN, 5, "ACTIVE");

        assertEquals(5, result.stockQuantity());
    }

    @Test
    void adminCannotDeactivateOwnAccount() {
        final UUID adminId = UUID.randomUUID();

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateTrangThaiNhanVien(adminId, adminId, "INACTIVE"));

        assertEquals("You cannot change the status of your own account", exception.getMessage());
        verify(repository, never()).updateTrangThaiNhanVien(any(), any());
    }

    @Test
    void adminCannotChangeOwnRole() {
        final UUID adminId = UUID.randomUUID();

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateNhanVienVaiTro(adminId, adminId, "THU_NGAN"));

        assertEquals("You cannot change the role of your own account", exception.getMessage());
        verify(repository, never()).updateNhanVienVaiTro(any(), any());
    }

    @Test
    void lastActiveAdminCannotBeDeactivated() {
        final UUID lastAdminId = UUID.randomUUID();
        when(repository.findNhanVien(lastAdminId)).thenReturn(Optional.of(activeAdmin(lastAdminId)));
        when(repository.lockActiveAdminIds()).thenReturn(List.of(lastAdminId));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateTrangThaiNhanVien(UUID.randomUUID(), lastAdminId, "inactive"));

        assertEquals("At least one active ADMIN account is required", exception.getMessage());
        verify(repository, never()).updateTrangThaiNhanVien(any(), any());
    }

    @Test
    void lastActiveAdminCannotBeDemoted() {
        final UUID lastAdminId = UUID.randomUUID();
        when(repository.findNhanVien(lastAdminId)).thenReturn(Optional.of(activeAdmin(lastAdminId)));
        when(repository.lockActiveAdminIds()).thenReturn(List.of(lastAdminId));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateNhanVienVaiTro(UUID.randomUUID(), lastAdminId, "QUAN_LY"));

        assertEquals("At least one active ADMIN account is required", exception.getMessage());
        verify(repository, never()).updateNhanVienVaiTro(any(), any());
    }

    @Test
    void adminCanBeDeactivatedWhileAnotherActiveAdminRemains() {
        final UUID actorId = UUID.randomUUID();
        final UUID targetId = UUID.randomUUID();
        when(repository.findNhanVien(targetId)).thenReturn(Optional.of(activeAdmin(targetId)));
        when(repository.lockActiveAdminIds()).thenReturn(List.of(actorId, targetId));
        when(repository.updateTrangThaiNhanVien(targetId, "INACTIVE")).thenReturn(Optional.of(
                new AdminNhanVienResult(targetId, "Second Admin", "admin2", "ADMIN", "INACTIVE")));

        final AdminNhanVienResult result = service.updateTrangThaiNhanVien(actorId, targetId, "INACTIVE");

        assertEquals("INACTIVE", result.status());
    }

    @Test
    void changingNonAdminDoesNotLockAdminRows() {
        final UUID cashierId = UUID.randomUUID();
        when(repository.findNhanVien(cashierId)).thenReturn(Optional.of(
                new AdminNhanVienResult(cashierId, "Cashier", "cashier", "THU_NGAN", "ACTIVE")));
        when(repository.updateTrangThaiNhanVien(cashierId, "INACTIVE")).thenReturn(Optional.of(
                new AdminNhanVienResult(cashierId, "Cashier", "cashier", "THU_NGAN", "INACTIVE")));

        service.updateTrangThaiNhanVien(UUID.randomUUID(), cashierId, "INACTIVE");

        verify(repository, never()).lockActiveAdminIds();
    }

    @Test
    void promotingToAdminOrActivatingSkipsTheGuard() {
        final UUID targetId = UUID.randomUUID();
        when(repository.updateNhanVienVaiTro(targetId, "ADMIN")).thenReturn(Optional.of(
                new AdminNhanVienResult(targetId, "Manager", "manager", "ADMIN", "ACTIVE")));
        when(repository.updateTrangThaiNhanVien(targetId, "ACTIVE")).thenReturn(Optional.of(
                new AdminNhanVienResult(targetId, "Manager", "manager", "ADMIN", "ACTIVE")));

        service.updateNhanVienVaiTro(UUID.randomUUID(), targetId, "ADMIN");
        service.updateTrangThaiNhanVien(UUID.randomUUID(), targetId, "ACTIVE");

        verify(repository, never()).findNhanVien(any());
        verify(repository, never()).lockActiveAdminIds();
    }

    @Test
    void deactivatingStaffRevokesTheirSessions() {
        final UUID cashierId = UUID.randomUUID();
        when(repository.findNhanVien(cashierId)).thenReturn(Optional.of(
                new AdminNhanVienResult(cashierId, "Cashier", "cashier", "THU_NGAN", "ACTIVE")));
        when(repository.updateTrangThaiNhanVien(cashierId, "INACTIVE")).thenReturn(Optional.of(
                new AdminNhanVienResult(cashierId, "Cashier", "cashier", "THU_NGAN", "INACTIVE")));

        service.updateTrangThaiNhanVien(UUID.randomUUID(), cashierId, "INACTIVE");

        assertEquals(List.of(cashierId), revokedStaff);
    }

    @Test
    void activatingStaffKeepsTheirSessions() {
        final UUID cashierId = UUID.randomUUID();
        when(repository.updateTrangThaiNhanVien(cashierId, "ACTIVE")).thenReturn(Optional.of(
                new AdminNhanVienResult(cashierId, "Cashier", "cashier", "THU_NGAN", "ACTIVE")));

        service.updateTrangThaiNhanVien(UUID.randomUUID(), cashierId, "ACTIVE");

        assertEquals(List.of(), revokedStaff);
    }

    private static AdminNhanVienResult activeAdmin(final UUID id) {
        return new AdminNhanVienResult(id, "Admin", "admin-" + id, "ADMIN", "ACTIVE");
    }

    @Test
    void auditValueIsJsonForAdminChanges() {
        final UUID id = UUID.randomUUID();
        final UUID actorId = UUID.randomUUID();
        when(repository.insertLoaiSan(any(),
                eq("A10"),
                eq(BigDecimal.valueOf(100000)),
                eq("front"),
                eq("SAN_SONG"))).thenReturn(new AdminLoaiSanResult(id,
                "A10",
                BigDecimal.valueOf(100000),
                "front",
                "SAN_SONG"));

        service.createLoaiSan(actorId, "A10", BigDecimal.valueOf(100000), "front", "SAN_SONG");

        verify(auditLogPort).record(eq(actorId),
                eq("ADMIN_COURT_CREATED"),
                eq("COURT"),
                eq(id),
                org.mockito.ArgumentMatchers.startsWith("{\"value\":\""));
    }
}


