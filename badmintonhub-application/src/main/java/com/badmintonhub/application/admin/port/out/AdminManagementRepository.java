package com.badmintonhub.application.admin.port.out;

import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.admin.result.AdminPromotionResult;
import com.badmintonhub.application.admin.result.AdminServiceItemResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdminManagementRepository {

    boolean courtCodeExists(String code, UUID excludedId);
    AdminCourtResult insertCourt(UUID id, String code, BigDecimal basePricePerHour, String locationNote, String status);
    Optional<AdminCourtResult> updateCourt(UUID id, String code, BigDecimal basePricePerHour, String locationNote, String status);
    Optional<AdminCourtResult> updateCourtStatus(UUID id, String status);
    List<AdminCourtResult> listCourts();

    AdminServiceItemResult insertServiceItem(UUID id, String name, String type, BigDecimal price, int stockQuantity, String status);
    Optional<AdminServiceItemResult> updateServiceItem(UUID id, String name, String type, BigDecimal price, int stockQuantity, String status);
    Optional<AdminServiceItemResult> adjustServiceItemStock(UUID id, int adjustment);
    Optional<AdminServiceItemResult> updateServiceItemStatus(UUID id, String status);
    List<AdminServiceItemResult> listServiceItems();

    boolean promotionCodeExists(String code, UUID excludedId);
    AdminPromotionResult insertPromotion(UUID id, String code, String discountType, BigDecimal discountValue,
                                         int remainingQuantity, LocalDateTime expiredAt, String status);
    Optional<AdminPromotionResult> updatePromotion(UUID id, String code, String discountType, BigDecimal discountValue,
                                                   int remainingQuantity, LocalDateTime expiredAt, String status);
    Optional<AdminPromotionResult> updatePromotionStatus(UUID id, String status);
    List<AdminPromotionResult> listPromotions();

    boolean usernameExists(String username);
    AdminEmployeeResult insertEmployee(UUID id, String fullName, String username, String passwordHash, String role, String status);
    Optional<AdminEmployeeResult> updateEmployeeStatus(UUID id, String status);
    Optional<AdminEmployeeResult> updateEmployeeRole(UUID id, String role);
    List<AdminEmployeeResult> listEmployees();
}
