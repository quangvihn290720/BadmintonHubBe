package com.badmintonhub.adapter.security.config;

public final class SecurityConstants {

    private SecurityConstants() {
        // Prevent instantiation
    }

    public static final String[] PUBLIC_ENDPOINTS = {"/api/v1/health",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout",
            "/actuator/health",
            "/api/v1/webhooks/payments/mock",
            "/api/v1/customer/auth/**",
            "/error"};

    // Self-service customer API (role CUSTOMER only)
    public static final String CUSTOMER_PATHS = "/api/v1/customer/**";

    // ADMIN-only customer account management & email audit
    public static final String[] ADMIN_ONLY_PATHS = {"/api/v1/admin/nhanviens/**",
            "/api/v1/admin/customer-accounts",
            "/api/v1/admin/customer-accounts/**",
            "/api/v1/admin/email-logs"};

    public static final String[] DEV_ONLY_ENDPOINTS = {"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"};

    // LichDat endpoints requiring ADMIN, QUAN_LY, THU_NGAN roles
    public static final String BOOKINGS_PATH = "/api/v1/lichdats";
    public static final String BOOKING_DETAIL_PATH = "/api/v1/lichdats/*";
    public static final String BOOKING_CHECK_IN_PATH = "/api/v1/lichdats/*/check-in";
    public static final String BOOKING_SERVICE_ITEMS_PATH = "/api/v1/lichdats/*/service-items";
    public static final String BOOKING_CHECK_OUT_PATH = "/api/v1/lichdats/*/check-out";
    public static final String BOOKING_PROMOTION_PATH = "/api/v1/lichdats/*/khuyenmai";
    public static final String BOOKING_CANCEL_PATH = "/api/v1/lichdats/*/cancel";
    public static final String BOOKING_SCHEDULE_PATH = "/api/v1/lichdats/*/schedule";
    public static final String PAYMENT_INTENTS_PATH = "/api/v1/payments/intents";
    public static final String PAYMENT_INTENTS_DETAIL_PATH = "/api/v1/payments/intents/*";

    // General read-only resource endpoints requiring ADMIN, QUAN_LY, THU_NGAN roles
    public static final String[] GENERAL_GET_ENDPOINTS = {"/api/v1/loaisans",
            "/api/v1/service-items",
            "/api/v1/khuyenmais/available",
            "/api/v1/lichdats/*",
            "/api/v1/schedules",
            "/api/v1/khachhangs",
            "/api/v1/khachhangs/**",
            "/api/v1/thanhtoans"};

    // Reports endpoint requiring ADMIN, QUAN_LY roles
    public static final String[] REPORT_ENDPOINTS = {"/api/v1/reports/daily-revenue", "/api/v1/reports/revenue-range"};

    // Admin endpoints
    public static final String ADMIN_EMPLOYEES_PATH = "/api/v1/admin/nhanviens/**";

    public static final String[] ADMIN_AND_QUAN_LY_PATHS = {"/api/v1/admin/loaisans/**",
            "/api/v1/admin/service-items/**",
            "/api/v1/admin/khuyenmais/**",
            "/api/v1/admin/price-rules/**",
            "/api/v1/admin/audit-logs",
            "/api/v1/admin/audit-logs/**"};

    public static final String[] KHACH_HANG_WRITE_PATHS = {"/api/v1/khachhangs", "/api/v1/khachhangs/**"};
}


