package com.badmintonhub.application.admin.service;

import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.port.out.AdminManagementRepository;
import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.admin.port.out.StaffSessionRevocationPort;
import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.admin.result.AdminKhuyenMaiResult;
import com.badmintonhub.application.admin.result.AdminDichVuResult;
import com.badmintonhub.application.audit.port.out.AuditLogPort;
import com.badmintonhub.domain.loaisan.TrangThaiVanHanh;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.badmintonhub.domain.khuyenmai.LoaiGiamGia;
import com.badmintonhub.domain.dichvu.TrangThaiDichVu;
import com.badmintonhub.domain.dichvu.LoaiDichVu;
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

    private static final Set<String> COURT_STATUSES =
            Arrays.stream(TrangThaiVanHanh.values()).map(Enum::name).collect(Collectors.toSet());
    private static final Set<String> ACTIVE_STATUSES =
            Arrays.stream(TrangThaiDichVu.values()).map(Enum::name).collect(Collectors.toSet());
    private static final Set<String> SERVICE_TYPES =
            Arrays.stream(LoaiDichVu.values()).map(Enum::name).collect(Collectors.toSet());
    private static final Set<String> DISCOUNT_TYPES =
            Arrays.stream(LoaiGiamGia.values()).map(Enum::name).collect(Collectors.toSet());
    private static final Set<String> EMPLOYEE_ROLES =
            Arrays.stream(VaiTro.values()).map(Enum::name).collect(Collectors.toSet());
    private static final String ADMIN = VaiTro.ADMIN.name();
    private static final String ACTIVE = TrangThaiDichVu.ACTIVE.name();

    private final AdminManagementRepository repository;
    private final PasswordHashPort passwordHashPort;
    private final AuditLogPort auditLogPort;
    private final StaffSessionRevocationPort staffSessions;

    public AdminManagementApplicationService(final AdminManagementRepository repository,
                                             final PasswordHashPort passwordHashPort,
                                             final AuditLogPort auditLogPort,
                                             final StaffSessionRevocationPort staffSessions) {
        this.repository = repository;
        this.passwordHashPort = passwordHashPort;
        this.auditLogPort = auditLogPort;
        this.staffSessions = staffSessions;
    }

    @Override
    public AdminLoaiSanResult createLoaiSan(final UUID actorId,
                                            final String code,
                                            final BigDecimal basePricePerHour,
                                            final String locationNote,
                                            final String status) {
        validateLoaiSan(code, basePricePerHour, status);
        if (repository.loaisanCodeExists(normalizeCode(code), null)) {
            throw validation("LoaiSan code already exists");
        }
        final AdminLoaiSanResult result = repository.insertLoaiSan(UUID.randomUUID(),
                normalizeCode(code),
                basePricePerHour,
                locationNote,
                normalize(status));
        audit(actorId, "ADMIN_COURT_CREATED", "COURT", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminLoaiSanResult updateLoaiSan(final UUID actorId,
                                            final UUID loaisanId,
                                            final String code,
                                            final BigDecimal basePricePerHour,
                                            final String locationNote,
                                            final String status) {
        validateLoaiSan(code, basePricePerHour, status);
        if (repository.loaisanCodeExists(normalizeCode(code), loaisanId)) {
            throw validation("LoaiSan code already exists");
        }
        final AdminLoaiSanResult result = repository.updateLoaiSan(loaisanId,
                normalizeCode(code),
                basePricePerHour,
                locationNote,
                normalize(status)).orElseThrow(() -> notFound("LoaiSan not found"));
        audit(actorId, "ADMIN_COURT_UPDATED", "COURT", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminLoaiSanResult updateTrangThaiVanHanh(final UUID actorId, final UUID loaisanId, final String status) {
        requireIn("status", status, COURT_STATUSES);
        final AdminLoaiSanResult result = repository.updateTrangThaiVanHanh(loaisanId, normalize(status))
                .orElseThrow(() -> notFound("LoaiSan not found"));
        audit(actorId, "ADMIN_COURT_STATUS_UPDATED", "COURT", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminLoaiSanResult> listLoaiSans() {
        return repository.listLoaiSans();
    }

    @Override
    public AdminDichVuResult createDichVu(final UUID actorId,
                                          final String name,
                                          final String type,
                                          final BigDecimal price,
                                          final int stockQuantity,
                                          final String status) {
        validateDichVu(name, type, price, stockQuantity, status);
        final AdminDichVuResult result = repository.insertDichVu(UUID.randomUUID(),
                name.trim(),
                normalize(type),
                price,
                stockQuantity,
                normalize(status));
        audit(actorId, "ADMIN_SERVICE_ITEM_CREATED", "SERVICE_ITEM", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminDichVuResult updateDichVu(final UUID actorId,
                                          final UUID dichVuId,
                                          final String name,
                                          final String type,
                                          final BigDecimal price,
                                          final int stockQuantity,
                                          final String status) {
        validateDichVu(name, type, price, stockQuantity, status);
        final AdminDichVuResult result =
                repository.updateDichVu(dichVuId, name.trim(), normalize(type), price, stockQuantity, normalize(status))
                        .orElseThrow(() -> notFound("Service item not found"));
        audit(actorId, "ADMIN_SERVICE_ITEM_UPDATED", "SERVICE_ITEM", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminDichVuResult adjustDichVuStock(final UUID actorId,
                                               final UUID dichVuId,
                                               final int adjustment,
                                               final String reason) {
        if (adjustment == 0) {
            throw validation("Stock adjustment must not be zero");
        }
        if (reason == null || reason.isBlank()) {
            throw validation("Stock adjustment reason is required");
        }
        final AdminDichVuResult result = repository.adjustDichVuStock(dichVuId, adjustment)
                .orElseThrow(() -> validation("Stock cannot go negative"));
        audit(actorId,
                "ADMIN_SERVICE_ITEM_STOCK_ADJUSTED",
                "SERVICE_ITEM",
                result.id(),
                result + ", adjustment=" + adjustment + ", reason=" + reason);
        return result;
    }

    @Override
    public AdminDichVuResult updateTrangThaiDichVu(final UUID actorId, final UUID dichVuId, final String status) {
        requireIn("status", status, ACTIVE_STATUSES);
        final AdminDichVuResult result = repository.updateTrangThaiDichVu(dichVuId, normalize(status))
                .orElseThrow(() -> notFound("Service item not found"));
        audit(actorId, "ADMIN_SERVICE_ITEM_STATUS_UPDATED", "SERVICE_ITEM", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminDichVuResult> listDichVus() {
        return repository.listDichVus();
    }

    @Override
    public AdminKhuyenMaiResult createKhuyenMai(final UUID actorId,
                                                final String code,
                                                final String loaiGiamGia,
                                                final BigDecimal discountValue,
                                                final int remainingQuantity,
                                                final LocalDateTime expiredAt,
                                                final String status) {
        validateKhuyenMai(code, loaiGiamGia, discountValue, remainingQuantity, expiredAt, status);
        if (repository.khuyenmaiCodeExists(normalizeCode(code), null)) {
            throw validation("KhuyenMai code already exists");
        }
        final AdminKhuyenMaiResult result = repository.insertKhuyenMai(UUID.randomUUID(),
                normalizeCode(code),
                normalize(loaiGiamGia),
                discountValue,
                remainingQuantity,
                expiredAt,
                normalize(status));
        audit(actorId, "ADMIN_PROMOTION_CREATED", "PROMOTION", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminKhuyenMaiResult updateKhuyenMai(final UUID actorId,
                                                final UUID khuyenmaiId,
                                                final String code,
                                                final String loaiGiamGia,
                                                final BigDecimal discountValue,
                                                final int remainingQuantity,
                                                final LocalDateTime expiredAt,
                                                final String status) {
        validateKhuyenMai(code, loaiGiamGia, discountValue, remainingQuantity, expiredAt, status);
        if (repository.khuyenmaiCodeExists(normalizeCode(code), khuyenmaiId)) {
            throw validation("KhuyenMai code already exists");
        }
        final AdminKhuyenMaiResult result = repository.updateKhuyenMai(khuyenmaiId,
                normalizeCode(code),
                normalize(loaiGiamGia),
                discountValue,
                remainingQuantity,
                expiredAt,
                normalize(status)).orElseThrow(() -> notFound("KhuyenMai not found"));
        audit(actorId, "ADMIN_PROMOTION_UPDATED", "PROMOTION", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminKhuyenMaiResult updateTrangThaiKhuyenMai(final UUID actorId,
                                                         final UUID khuyenmaiId,
                                                         final String status) {
        requireIn("status", status, ACTIVE_STATUSES);
        final AdminKhuyenMaiResult result = repository.updateTrangThaiKhuyenMai(khuyenmaiId, normalize(status))
                .orElseThrow(() -> notFound("KhuyenMai not found"));
        audit(actorId, "ADMIN_PROMOTION_STATUS_UPDATED", "PROMOTION", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminKhuyenMaiResult> listKhuyenMais() {
        return repository.listKhuyenMais();
    }

    @Override
    public AdminNhanVienResult createNhanVien(final UUID actorId,
                                              final String fullName,
                                              final String username,
                                              final String password,
                                              final String role,
                                              final String status) {
        validateNhanVien(fullName, username, password, role, status);
        if (repository.usernameExists(username.trim())) {
            throw validation("Username already exists");
        }
        final AdminNhanVienResult result = repository.insertNhanVien(UUID.randomUUID(),
                fullName.trim(),
                username.trim(),
                passwordHashPort.hash(password),
                normalize(role),
                normalize(status));
        audit(actorId, "ADMIN_EMPLOYEE_CREATED", "EMPLOYEE", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminNhanVienResult updateTrangThaiNhanVien(final UUID actorId, final UUID nhanvienId, final String status) {
        requireIn("status", status, ACTIVE_STATUSES);
        final String newStatus = normalize(status);
        if (nhanvienId.equals(actorId)) {
            throw validation("You cannot change the status of your own account");
        }
        guardLastActiveAdmin(nhanvienId, !ACTIVE.equals(newStatus));
        final AdminNhanVienResult result = repository.updateTrangThaiNhanVien(nhanvienId, newStatus)
                .orElseThrow(() -> notFound("NhanVien not found"));
        if (!ACTIVE.equals(newStatus)) {
            staffSessions.revokeStaffSessions(nhanvienId);
        }
        audit(actorId, "ADMIN_EMPLOYEE_STATUS_UPDATED", "EMPLOYEE", result.id(), result.toString());
        return result;
    }

    @Override
    public AdminNhanVienResult updateNhanVienVaiTro(final UUID actorId, final UUID nhanvienId, final String role) {
        requireIn("role", role, EMPLOYEE_ROLES);
        final String newRole = normalize(role);
        if (nhanvienId.equals(actorId)) {
            throw validation("You cannot change the role of your own account");
        }
        guardLastActiveAdmin(nhanvienId, !ADMIN.equals(newRole));
        final AdminNhanVienResult result = repository.updateNhanVienVaiTro(nhanvienId, newRole)
                .orElseThrow(() -> notFound("NhanVien not found"));
        audit(actorId, "ADMIN_EMPLOYEE_ROLE_UPDATED", "EMPLOYEE", result.id(), result.toString());
        return result;
    }

    @Override
    public List<AdminNhanVienResult> listNhanViens() {
        return repository.listNhanViens();
    }

    /**
     * Refuses a change that would leave the system with no active ADMIN, since nobody
     * could then manage staff accounts again. The active admin rows are locked before
     * counting, so two admins demoting each other at once cannot both succeed.
     */
    private void guardLastActiveAdmin(final UUID nhanvienId, final boolean changeRemovesAdminAccess) {
        if (!changeRemovesAdminAccess) {
            return;
        }
        final AdminNhanVienResult target = repository.findNhanVien(nhanvienId)
                .orElseThrow(() -> notFound("NhanVien not found"));
        if (!isActiveAdmin(target)) {
            return;
        }
        final List<UUID> activeAdminIds = repository.lockActiveAdminIds();
        if (activeAdminIds.contains(nhanvienId) && activeAdminIds.size() <= 1) {
            throw validation("At least one active ADMIN account is required");
        }
    }

    private boolean isActiveAdmin(final AdminNhanVienResult nhanVien) {
        return ADMIN.equals(nhanVien.role()) && ACTIVE.equals(nhanVien.status());
    }

    private void validateLoaiSan(final String code, final BigDecimal basePricePerHour, final String status) {
        requireText("code", code);
        if (basePricePerHour == null || basePricePerHour.signum() <= 0) {
            throw validation("LoaiSan base price must be positive");
        }
        requireIn("status", status, COURT_STATUSES);
    }

    private void validateDichVu(final String name,
                                final String type,
                                final BigDecimal price,
                                final int stockQuantity,
                                final String status) {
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

    private void validateKhuyenMai(final String code,
                                   final String loaiGiamGia,
                                   final BigDecimal discountValue,
                                   final int remainingQuantity,
                                   final LocalDateTime expiredAt,
                                   final String status) {
        requireText("code", code);
        requireIn("loaiGiamGia", loaiGiamGia, DISCOUNT_TYPES);
        if (discountValue == null || discountValue.signum() <= 0) {
            throw validation("KhuyenMai discount value must be positive");
        }
        if (remainingQuantity < 0) {
            throw validation("KhuyenMai remaining quantity cannot be negative");
        }
        if (expiredAt == null) {
            throw validation("KhuyenMai expiration is required");
        }
        requireIn("status", status, ACTIVE_STATUSES);
    }

    private void validateNhanVien(final String fullName,
                                  final String username,
                                  final String password,
                                  final String role,
                                  final String status) {
        requireText("fullName", fullName);
        requireText("username", username);
        requireText("password", password);
        com.badmintonhub.domain.taikhoan.PasswordPolicy.validate(password);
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

    private void audit(final UUID actorId,
                       final String action,
                       final String entityType,
                       final UUID entityId,
                       final String newValue) {
        auditLogPort.record(actorId, action, entityType, entityId, "{\"value\":\"" + escapeJson(newValue) + "\"}");
    }

    private String escapeJson(final String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}


