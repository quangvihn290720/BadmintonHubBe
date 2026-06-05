package com.badmintonhub.adapter.security.config;

import com.badmintonhub.adapter.in.web.booking.BookingController;
import com.badmintonhub.adapter.in.web.admin.AdminManagementController;
import com.badmintonhub.adapter.in.web.query.FrontendQueryController;
import com.badmintonhub.adapter.in.web.report.ReportController;
import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.result.AdminCourtResult;
import com.badmintonhub.application.admin.result.AdminEmployeeResult;
import com.badmintonhub.application.booking.port.in.AddBookingServiceItemUseCase;
import com.badmintonhub.application.booking.port.in.ApplyPromotionUseCase;
import com.badmintonhub.application.booking.port.in.CancelBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckInBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckOutBookingUseCase;
import com.badmintonhub.application.booking.port.in.CreateBookingUseCase;
import com.badmintonhub.application.booking.result.BookingStatusResult;
import com.badmintonhub.application.booking.result.CreateBookingResult;
import com.badmintonhub.application.query.port.in.GetBookingDetailUseCase;
import com.badmintonhub.application.query.port.in.GetScheduleUseCase;
import com.badmintonhub.application.query.port.in.ListAvailablePromotionsUseCase;
import com.badmintonhub.application.query.port.in.ListCourtsUseCase;
import com.badmintonhub.application.query.port.in.ListServiceItemsUseCase;
import com.badmintonhub.application.report.port.in.GetDailyRevenueReportUseCase;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.result.SignedAmount;
import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.employee.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({BookingController.class, ReportController.class, FrontendQueryController.class,
        AdminManagementController.class})
@ImportAutoConfiguration({
        SecurityAutoConfiguration.class,
        ServletWebSecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
})
@Import({BookingController.class, ReportController.class, FrontendQueryController.class,
        AdminManagementController.class, SecurityConfig.class})
class SecurityConfigTest {

    private static final String ROLE_ADMIN = Role.ADMIN.name();
    private static final String ROLE_MANAGER = Role.MANAGER.name();
    private static final String ROLE_CASHIER = Role.CASHIER.name();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateBookingUseCase createBookingUseCase;

    @MockitoBean
    private CheckInBookingUseCase checkInBookingUseCase;

    @MockitoBean
    private AddBookingServiceItemUseCase addBookingServiceItemUseCase;

    @MockitoBean
    private CheckOutBookingUseCase checkOutBookingUseCase;

    @MockitoBean
    private ApplyPromotionUseCase applyPromotionUseCase;

    @MockitoBean
    private CancelBookingUseCase cancelBookingUseCase;

    @MockitoBean
    private GetDailyRevenueReportUseCase getDailyRevenueReportUseCase;

    @MockitoBean
    private ListCourtsUseCase listCourtsUseCase;

    @MockitoBean
    private ListServiceItemsUseCase listServiceItemsUseCase;

    @MockitoBean
    private ListAvailablePromotionsUseCase listAvailablePromotionsUseCase;

    @MockitoBean
    private GetBookingDetailUseCase getBookingDetailUseCase;

    @MockitoBean
    private GetScheduleUseCase getScheduleUseCase;

    @MockitoBean
    private AdminManagementUseCase adminManagementUseCase;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @SpringBootConfiguration
    static class TestApplication {
    }

    @Test
    void bookingRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(APPLICATION_JSON)
                        .content(validBookingRequest()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bookingAcceptsAuthenticatedCashier() throws Exception {
        when(createBookingUseCase.createBooking(any())).thenReturn(new CreateBookingResult(
                new BookingId(UUID.randomUUID()),
                "BK-20260605-180000000-ABC123",
                BookingStatus.PENDING_DEPOSIT
        ));

        mockMvc.perform(post("/api/v1/bookings")
                        .with(jwt().jwt(token -> token.claim("role", ROLE_CASHIER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_CASHIER)))
                        .contentType(APPLICATION_JSON)
                        .content(validBookingRequest()))
                .andExpect(status().isOk());
    }

    @Test
    void lifecycleEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/bookings/{bookingId}/check-in", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lifecycleEndpointAcceptsAuthenticatedCashier() throws Exception {
        when(checkInBookingUseCase.checkIn(any())).thenReturn(new BookingStatusResult(
                new BookingId(UUID.randomUUID()),
                "BK-20260605-180000000-ABC123",
                BookingStatus.PLAYING
        ));

        mockMvc.perform(post("/api/v1/bookings/{bookingId}/check-in", UUID.randomUUID())
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_CASHIER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_CASHIER))))
                .andExpect(status().isOk());
    }

    @Test
    void reportsRejectCashier() throws Exception {
        mockMvc.perform(get("/api/v1/reports/daily-revenue?date=2026-06-05")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_CASHIER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_CASHIER))))
                .andExpect(status().isForbidden());
    }

    @Test
    void reportsAcceptManager() throws Exception {
        when(getDailyRevenueReportUseCase.getDailyRevenue(any())).thenReturn(new DailyRevenueReportResult(
                LocalDate.of(2026, 6, 5),
                com.badmintonhub.domain.shared.Money.zero(),
                com.badmintonhub.domain.shared.Money.zero(),
                com.badmintonhub.domain.shared.Money.zero(),
                com.badmintonhub.domain.shared.Money.zero(),
                com.badmintonhub.domain.shared.Money.zero(),
                com.badmintonhub.domain.shared.Money.zero(),
                com.badmintonhub.domain.shared.Money.zero(),
                0,
                0,
                com.badmintonhub.domain.shared.Money.zero(),
                Map.<com.badmintonhub.domain.payment.PaymentMethod, SignedAmount>of()
        ));

        mockMvc.perform(get("/api/v1/reports/daily-revenue?date=2026-06-05")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_MANAGER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_MANAGER))))
                .andExpect(status().isOk());
    }

    @Test
    void frontendReadEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/courts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void frontendReadEndpointAcceptsCashier() throws Exception {
        when(listCourtsUseCase.listCourts()).thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/v1/courts")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_CASHIER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_CASHIER))))
                .andExpect(status().isOk());
    }

    @Test
    void cashierCannotAccessAdminCourtEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/admin/courts")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111113")
                                        .claim("role", ROLE_CASHIER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_CASHIER)))
                        .contentType(APPLICATION_JSON)
                        .content(courtRequest()))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCanManageCourts() throws Exception {
        when(adminManagementUseCase.createCourt(any(), any(), any(), any(), any())).thenReturn(new AdminCourtResult(
                UUID.randomUUID(), "A09", BigDecimal.valueOf(100000), "demo", "AVAILABLE"));

        mockMvc.perform(post("/api/v1/admin/courts")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111112")
                                        .claim("role", ROLE_MANAGER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_MANAGER)))
                        .contentType(APPLICATION_JSON)
                        .content(courtRequest()))
                .andExpect(status().isOk());
    }

    @Test
    void managerCannotManageEmployees() throws Exception {
        mockMvc.perform(post("/api/v1/admin/employees")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111112")
                                        .claim("role", ROLE_MANAGER))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_MANAGER)))
                        .contentType(APPLICATION_JSON)
                        .content(employeeRequest()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateEmployeeWithoutPasswordHashInResponse() throws Exception {
        when(adminManagementUseCase.createEmployee(any(), any(), any(), any(), any(), any()))
                .thenReturn(new AdminEmployeeResult(UUID.randomUUID(), "New Cashier", "newcashier",
                        "CASHIER", "ACTIVE"));

        mockMvc.perform(post("/api/v1/admin/employees")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_ADMIN))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_ADMIN)))
                        .contentType(APPLICATION_JSON)
                        .content(employeeRequest()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("passwordHash"))))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("$2a$"))));
    }

    private String validBookingRequest() {
        return """
                {
                  "employeeId": "11111111-1111-1111-1111-111111111111",
                  "courtId": "22222222-2222-2222-2222-222222222222",
                  "startTime": "2026-06-05T18:00:00",
                  "endTime": "2026-06-05T20:00:00",
                  "depositAmount": 0
                }
                """;
    }

    private String courtRequest() {
        return """
                {
                  "code": "A09",
                  "basePricePerHour": 100000,
                  "locationNote": "demo",
                  "status": "AVAILABLE"
                }
                """;
    }

    private String employeeRequest() {
        return """
                {
                  "fullName": "New Cashier",
                  "username": "newcashier",
                  "password": "secret",
                  "role": "CASHIER",
                  "status": "ACTIVE"
                }
                """;
    }
}
