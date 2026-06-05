package com.badmintonhub.application.admin.port.in;

import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.admin.result.AdminPromotionResult;
import com.badmintonhub.application.admin.result.AdminServiceItemResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AdminManagementUseCase {

    AdminCourtResult createCourt(UUID actorId, String code, BigDecimal basePricePerHour, String locationNote, String status);
    AdminCourtResult updateCourt(UUID actorId, UUID courtId, String code, BigDecimal basePricePerHour, String locationNote, String status);
    AdminCourtResult updateCourtStatus(UUID actorId, UUID courtId, String status);
    List<AdminCourtResult> listCourts();

    AdminServiceItemResult createServiceItem(UUID actorId, String name, String type, BigDecimal price, int stockQuantity, String status);
    AdminServiceItemResult updateServiceItem(UUID actorId, UUID serviceItemId, String name, String type, BigDecimal price, int stockQuantity, String status);
    AdminServiceItemResult adjustServiceItemStock(UUID actorId, UUID serviceItemId, int adjustment, String reason);
    AdminServiceItemResult updateServiceItemStatus(UUID actorId, UUID serviceItemId, String status);
    List<AdminServiceItemResult> listServiceItems();

    AdminPromotionResult createPromotion(UUID actorId, String code, String discountType, BigDecimal discountValue,
                                         int remainingQuantity, LocalDateTime expiredAt, String status);
    AdminPromotionResult updatePromotion(UUID actorId, UUID promotionId, String code, String discountType,
                                         BigDecimal discountValue, int remainingQuantity, LocalDateTime expiredAt,
                                         String status);
    AdminPromotionResult updatePromotionStatus(UUID actorId, UUID promotionId, String status);
    List<AdminPromotionResult> listPromotions();

    AdminEmployeeResult createEmployee(UUID actorId, String fullName, String username, String password, String role, String status);
    AdminEmployeeResult updateEmployeeStatus(UUID actorId, UUID employeeId, String status);
    AdminEmployeeResult updateEmployeeRole(UUID actorId, UUID employeeId, String role);
    List<AdminEmployeeResult> listEmployees();
}
