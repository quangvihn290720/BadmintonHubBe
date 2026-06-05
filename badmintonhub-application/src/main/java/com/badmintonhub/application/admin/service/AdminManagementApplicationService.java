package com.badmintonhub.application.admin.service;

import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.admin.result.AdminPromotionResult;
import com.badmintonhub.application.admin.result.AdminServiceItemResult;
import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.domain.court.CourtStatus;
import com.badmintonhub.domain.employee.Role;
import com.badmintonhub.domain.promotion.DiscountType;
import com.badmintonhub.domain.serviceitem.ServiceItemStatus;
import com.badmintonhub.domain.serviceitem.ServiceItemType;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class AdminManagementApplicationService implements AdminManagementUseCase {

    private static final Set<String> COURT_STATUSES = Arrays.stream(CourtStatus.values())
            .map(Enum::name)
            .collect(Collectors.toSet());
    private static final Set<String> ACTIVE_STATUSES = Arrays.stream(ServiceItemStatus.values())
            .map(Enum::name)
            .collect(Collectors.toSet());
    private static final Set<String> SERVICE_TYPES = Arrays.stream(ServiceItemType.values())
            .map(Enum::name)
            .collect(Collectors.toSet());
    private static final Set<String> DISCOUNT_TYPES = Arrays.stream(DiscountType.values())
            .map(Enum::name)
            .collect(Collectors.toSet());
    private static final Set<String> EMPLOYEE_ROLES = Arrays.stream(Role.values())
            .map(Enum::name)
            .collect(Collectors.toSet());

    private final AdminManagementRepository repository;
    private final PasswordHashPort passwordHashPort;
    private final AuditLogPort auditLogPort;

    public AdminManagementApplicationService(final AdminManagementRepository repository,
                                             final PasswordHashPort passwordHashPort,
                                             final AuditLogPort auditLogPort) {
        this.repository = repository;
        this.passwordHashPort = passwordHashPort;
        this.auditLogPort = auditLogPort;
    }

    @Override
    public AdminCourtResult createCourt(final UUID actorId, final String code, final BigDecimal basePricePerHour,
                                        final String locationNote, final String status) {
        validateCourt(code, basePricePerHour, status);
        if (repository.courtCodeExists(normalizeCode(code), null)) {
            throw validation("Court code already exists");
        }
        final AdminCourtResult result = repository.insertCourt(UUID.randomUUID(), normalizeCode(code),
                basePricePerHour, locationNote, normalize(status));
        audit(actorId, "ADMIN_COURT_CREATED", "COURT", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminCourtResult updateCourt(final UUID actorId, final UUID courtId, final String code,
                                        final BigDecimal basePricePerHour, final String locationNote,
                                        final String status) {
        validateCourt(code, basePricePerHour, status);
        if (repository.courtCodeExists(normalizeCode(code), courtId)) {
            throw validation("Court code already exists");
        }
        final AdminCourtResult result = repository.updateCourt(courtId, normalizeCode(code), basePricePerHour,
                locationNote, normalize(status)).orElseThrow(() -> notFound("Court not found"));
        audit(actorId, "ADMIN_COURT_UPDATED", "COURT", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminCourtResult updateCourtStatus(final UUID actorId, final UUID courtId, final String status) {
        requireIn("status", status, COURT_STATUSES);
        final AdminCourtResult result = repository.updateCourtStatus(courtId, normalize(status))
                .orElseThrow(() -> notFound("Court not found"));
        audit(actorId, "ADMIN_COURT_STATUS_UPDATED", "COURT", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminCourtResult> listCourts() {
        return repository.listCourts();
    }

    @Override
    public AdminServiceItemResult createServiceItem(final UUID actorId, final String name, final String type,
                                                    final BigDecimal price, final int stockQuantity,
                                                    final String status) {
        validateServiceItem(name, type, price, stockQuantity, status);
        final AdminServiceItemResult result = repository.insertServiceItem(UUID.randomUUID(), name.trim(),
                normalize(type), price, stockQuantity, normalize(status));
        audit(actorId, "ADMIN_SERVICE_ITEM_CREATED", "SERVICE_ITEM", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminServiceItemResult updateServiceItem(final UUID actorId, final UUID serviceItemId, final String name,
                                                    final String type, final BigDecimal price, final int stockQuantity,
                                                    final String status) {
        validateServiceItem(name, type, price, stockQuantity, status);
        final AdminServiceItemResult result = repository.updateServiceItem(serviceItemId, name.trim(), normalize(type),
                price, stockQuantity, normalize(status)).orElseThrow(() -> notFound("Service item not found"));
        audit(actorId, "ADMIN_SERVICE_ITEM_UPDATED", "SERVICE_ITEM", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminServiceItemResult adjustServiceItemStock(final UUID actorId, final UUID serviceItemId,
                                                         final int adjustment, final String reason) {
        if (adjustment == 0) {
            throw validation("Stock adjustment must not be zero");
        }
        if (reason == null || reason.isBlank()) {
            throw validation("Stock adjustment reason is required");
        }
        final AdminServiceItemResult result = repository.adjustServiceItemStock(serviceItemId, adjustment)
                .orElseThrow(() -> validation("Stock cannot go negative"));
        audit(actorId, "ADMIN_SERVICE_ITEM_STOCK_ADJUSTED", "SERVICE_ITEM", result.id(),
                result + ", adjustment=" + adjustment + ", reason=" + reason);
        return result;
    }

    @Override
    public AdminServiceItemResult updateServiceItemStatus(final UUID actorId, final UUID serviceItemId,
                                                          final String status) {
        requireIn("status", status, ACTIVE_STATUSES);
        final AdminServiceItemResult result = repository.updateServiceItemStatus(serviceItemId, normalize(status))
                .orElseThrow(() -> notFound("Service item not found"));
        audit(actorId, "ADMIN_SERVICE_ITEM_STATUS_UPDATED", "SERVICE_ITEM", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminServiceItemResult> listServiceItems() {
        return repository.listServiceItems();
    }

    @Override
    public AdminPromotionResult createPromotion(final UUID actorId, final String code, final String discountType,
                                                final BigDecimal discountValue, final int remainingQuantity,
                                                final LocalDateTime expiredAt, final String status) {
        validatePromotion(code, discountType, discountValue, remainingQuantity, expiredAt, status);
        if (repository.promotionCodeExists(normalizeCode(code), null)) {
            throw validation("Promotion code already exists");
        }
        final AdminPromotionResult result = repository.insertPromotion(UUID.randomUUID(), normalizeCode(code),
                normalize(discountType), discountValue, remainingQuantity, expiredAt, normalize(status));
        audit(actorId, "ADMIN_PROMOTION_CREATED", "PROMOTION", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminPromotionResult updatePromotion(final UUID actorId, final UUID promotionId, final String code,
                                                final String discountType, final BigDecimal discountValue,
                                                final int remainingQuantity, final LocalDateTime expiredAt,
                                                final String status) {
        validatePromotion(code, discountType, discountValue, remainingQuantity, expiredAt, status);
        if (repository.promotionCodeExists(normalizeCode(code), promotionId)) {
            throw validation("Promotion code already exists");
        }
        final AdminPromotionResult result = repository.updatePromotion(promotionId, normalizeCode(code),
                normalize(discountType), discountValue, remainingQuantity, expiredAt, normalize(status))
                .orElseThrow(() -> notFound("Promotion not found"));
        audit(actorId, "ADMIN_PROMOTION_UPDATED", "PROMOTION", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminPromotionResult updatePromotionStatus(final UUID actorId, final UUID promotionId, final String status) {
        requireIn("status", status, ACTIVE_STATUSES);
        final AdminPromotionResult result = repository.updatePromotionStatus(promotionId, normalize(status))
                .orElseThrow(() -> notFound("Promotion not found"));
        audit(actorId, "ADMIN_PROMOTION_STATUS_UPDATED", "PROMOTION", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminPromotionResult> listPromotions() {
        return repository.listPromotions();
    }

    @Override
    public AdminEmployeeResult createEmployee(final UUID actorId, final String fullName, final String username,
                                              final String password, final String role, final String status) {
        validateEmployee(fullName, username, password, role, status);
        if (repository.usernameExists(username.trim())) {
            throw validation("Username already exists");
        }
        final AdminEmployeeResult result = repository.insertEmployee(UUID.randomUUID(), fullName.trim(), username.trim(),
                passwordHashPort.hash(password), normalize(role), normalize(status));
        audit(actorId, "ADMIN_EMPLOYEE_CREATED", "EMPLOYEE", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminEmployeeResult updateEmployeeStatus(final UUID actorId, final UUID employeeId, final String status) {
        requireIn("status", status, ACTIVE_STATUSES);
        final AdminEmployeeResult result = repository.updateEmployeeStatus(employeeId, normalize(status))
                .orElseThrow(() -> notFound("Employee not found"));
        audit(actorId, "ADMIN_EMPLOYEE_STATUS_UPDATED", "EMPLOYEE", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminEmployeeResult updateEmployeeRole(final UUID actorId, final UUID employeeId, final String role) {
        requireIn("role", role, EMPLOYEE_ROLES);
        final AdminEmployeeResult result = repository.updateEmployeeRole(employeeId, normalize(role))
                .orElseThrow(() -> notFound("Employee not found"));
        audit(actorId, "ADMIN_EMPLOYEE_ROLE_UPDATED", "EMPLOYEE", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminEmployeeResult> listEmployees() {
        return repository.listEmployees();
    }

    private void validateCourt(final String code, final BigDecimal basePricePerHour, final String status) {
        requireText("code", code);
        if (basePricePerHour == null || basePricePerHour.signum() <= 0) {
            throw validation("Court base price must be positive");
        }
        requireIn("status", status, COURT_STATUSES);
    }

    private void validateServiceItem(final String name, final String type, final BigDecimal price,
                                     final int stockQuantity, final String status) {
        requireText("name", name);
        requireIn("type", type, SERVICE_TYPES);
        if (price == null || price.signum() < 0) {
            throw validation("Service item price cannot be negative");
        }
        if (stockQuantity < 0) {
            throw validation("Stock cannot be negative");
        }
        requireIn("status", status, ACTIVE_STATUSES);
    }

    private void validatePromotion(final String code, final String discountType, final BigDecimal discountValue,
                                   final int remainingQuantity, final LocalDateTime expiredAt, final String status) {
        requireText("code", code);
        requireIn("discountType", discountType, DISCOUNT_TYPES);
        if (discountValue == null || discountValue.signum() <= 0) {
            throw validation("Promotion discount value must be positive");
        }
        if (remainingQuantity < 0) {
            throw validation("Promotion remaining quantity cannot be negative");
        }
        if (expiredAt == null) {
            throw validation("Promotion expiration is required");
        }
        requireIn("status", status, ACTIVE_STATUSES);
    }

    private void validateEmployee(final String fullName, final String username, final String password,
                                  final String role, final String status) {
        requireText("fullName", fullName);
        requireText("username", username);
        requireText("password", password);
        requireIn("role", role, EMPLOYEE_ROLES);
        requireIn("status", status, ACTIVE_STATUSES);
    }

    private void requireText(final String field, final String value) {
        if (value == null || value.isBlank()) {
            throw validation(field + " is required");
        }
    }

    private void requireIn(final String field, final String value, final Set<String> allowedValues) {
        if (value == null || !allowedValues.contains(normalize(value))) {
            throw validation(field + " is invalid");
        }
    }

    private String normalize(final String value) {
        return value.trim().toUpperCase();
    }

    private String normalizeCode(final String value) {
        return normalize(value);
    }

    private BusinessException validation(final String message) {
        return new BusinessException(ErrorCode.VALIDATION_ERROR, message);
    }

    private BusinessException notFound(final String message) {
        return new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, message);
    }

    private void audit(final UUID actorId, final String action, final String entityType, final UUID entityId,
                       final String newValue) {
        auditLogPort.record(actorId, action, entityType, entityId, "{\"value\":\"" + escapeJson(newValue) + "\"}");
    }

    private String escapeJson(final String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
