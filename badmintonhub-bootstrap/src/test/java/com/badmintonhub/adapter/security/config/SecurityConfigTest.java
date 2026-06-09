package com.badmintonhub.adapter.security.config;

import com.badmintonhub.adapter.in.web.lichdat.LichDatController;
import com.badmintonhub.adapter.in.web.admin.AdminManagementController;
import com.badmintonhub.adapter.in.web.query.FrontendQueryController;
import com.badmintonhub.adapter.in.web.report.ReportController;
import com.badmintonhub.application.admin.port.in.AdminManagementUseCase;
import com.badmintonhub.application.admin.result.AdminLoaiSanResult;
import com.badmintonhub.application.admin.result.AdminNhanVienResult;
import com.badmintonhub.application.lichdat.port.in.AddChiTietDichVuUseCase;
import com.badmintonhub.application.lichdat.port.in.ApplyKhuyenMaiUseCase;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckOutLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.result.TrangThaiLichDatResult;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.application.query.port.in.GetLichDatDetailUseCase;
import com.badmintonhub.application.query.port.in.GetScheduleUseCase;
import com.badmintonhub.application.query.port.in.ListAvailableKhuyenMaisUseCase;
import com.badmintonhub.application.query.port.in.ListLoaiSansUseCase;
import com.badmintonhub.application.query.port.in.ListDichVusUseCase;
import com.badmintonhub.application.report.port.in.GetDailyRevenueReportUseCase;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.result.SignedAmount;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import com.badmintonhub.domain.nhanvien.VaiTro;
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

@WebMvcTest({LichDatController.class, ReportController.class, FrontendQueryController.class,
        AdminManagementController.class})
@ImportAutoConfiguration({
        SecurityAutoConfiguration.class,
        ServletWebSecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
})
@Import({LichDatController.class, ReportController.class, FrontendQueryController.class,
        AdminManagementController.class, SecurityConfig.class})
class SecurityConfigTest {

    private static final String ROLE_ADMIN = VaiTro.ADMIN.name();
    private static final String ROLE_QUAN_LY = VaiTro.QUAN_LY.name();
    private static final String ROLE_THU_NGAN = VaiTro.THU_NGAN.name();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateLichDatUseCase createLichDatUseCase;

    @MockitoBean
    private CheckInLichDatUseCase checkInLichDatUseCase;

    @MockitoBean
    private AddChiTietDichVuUseCase addChiTietDichVuUseCase;

    @MockitoBean
    private CheckOutLichDatUseCase checkOutLichDatUseCase;

    @MockitoBean
    private ApplyKhuyenMaiUseCase applyKhuyenMaiUseCase;

    @MockitoBean
    private CancelLichDatUseCase cancelLichDatUseCase;

    @MockitoBean
    private com.badmintonhub.application.lichdat.port.in.RescheduleLichDatUseCase rescheduleLichDatUseCase;

    @MockitoBean
    private GetDailyRevenueReportUseCase getDailyRevenueReportUseCase;

    @MockitoBean
    private ListLoaiSansUseCase listLoaiSansUseCase;

    @MockitoBean
    private ListDichVusUseCase listDichVusUseCase;

    @MockitoBean
    private ListAvailableKhuyenMaisUseCase listAvailableKhuyenMaisUseCase;

    @MockitoBean
    private GetLichDatDetailUseCase getLichDatDetailUseCase;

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
    void lichdatRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/lichdats")
                        .contentType(APPLICATION_JSON)
                        .content(validLichDatRequest()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lichdatAcceptsAuthenticatedCashier() throws Exception {
        when(createLichDatUseCase.createLichDat(any())).thenReturn(new CreateLichDatResult(
                new LichDatId(UUID.randomUUID()),
                "BK-20260605-180000000-ABC123",
                TrangThaiLichDat.DA_COC
        ));

        mockMvc.perform(post("/api/v1/lichdats")
                        .with(jwt().jwt(token -> token.claim("role", ROLE_THU_NGAN))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_THU_NGAN)))
                        .contentType(APPLICATION_JSON)
                        .content(validLichDatRequest()))
                .andExpect(status().isOk());
    }

    @Test
    void lifecycleEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/lichdats/{lichdatId}/check-in", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lifecycleEndpointAcceptsAuthenticatedCashier() throws Exception {
        when(checkInLichDatUseCase.checkIn(any())).thenReturn(new TrangThaiLichDatResult(
                new LichDatId(UUID.randomUUID()),
                "BK-20260605-180000000-ABC123",
                TrangThaiLichDat.DANG_CHOI
        ));

        mockMvc.perform(post("/api/v1/lichdats/{lichdatId}/check-in", UUID.randomUUID())
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_THU_NGAN))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_THU_NGAN))))
                .andExpect(status().isOk());
    }

    @Test
    void reportsRejectCashier() throws Exception {
        mockMvc.perform(get("/api/v1/reports/daily-revenue?date=2026-06-05")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_THU_NGAN))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_THU_NGAN))))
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
                Map.<com.badmintonhub.domain.thanhtoan.PhuongThuc, SignedAmount>of()
        ));

        mockMvc.perform(get("/api/v1/reports/daily-revenue?date=2026-06-05")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_QUAN_LY))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_QUAN_LY))))
                .andExpect(status().isOk());
    }

    @Test
    void frontendReadEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/loaisans"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void frontendReadEndpointAcceptsCashier() throws Exception {
        when(listLoaiSansUseCase.listLoaiSans()).thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/v1/loaisans")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_THU_NGAN))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_THU_NGAN))))
                .andExpect(status().isOk());
    }

    @Test
    void cashierCannotAccessAdminLoaiSanEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/admin/loaisans")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111113")
                                        .claim("role", ROLE_THU_NGAN))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_THU_NGAN)))
                        .contentType(APPLICATION_JSON)
                        .content(loaisanRequest()))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCanManageLoaiSans() throws Exception {
        when(adminManagementUseCase.createLoaiSan(any(), any(), any(), any(), any())).thenReturn(new AdminLoaiSanResult(
                UUID.randomUUID(), "A09", BigDecimal.valueOf(100000), "demo", "SAN_SONG"));

        mockMvc.perform(post("/api/v1/admin/loaisans")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111112")
                                        .claim("role", ROLE_QUAN_LY))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_QUAN_LY)))
                        .contentType(APPLICATION_JSON)
                        .content(loaisanRequest()))
                .andExpect(status().isOk());
    }

    @Test
    void managerCannotManageNhanViens() throws Exception {
        mockMvc.perform(post("/api/v1/admin/nhanviens")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111112")
                                        .claim("role", ROLE_QUAN_LY))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_QUAN_LY)))
                        .contentType(APPLICATION_JSON)
                        .content(nhanvienRequest()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateNhanVienWithoutPasswordHashInResponse() throws Exception {
        when(adminManagementUseCase.createNhanVien(any(), any(), any(), any(), any(), any()))
                .thenReturn(new AdminNhanVienResult(UUID.randomUUID(), "New Cashier", "newcashier",
                        "THU_NGAN", "ACTIVE"));

        mockMvc.perform(post("/api/v1/admin/nhanviens")
                        .with(jwt().jwt(token -> token
                                        .subject("11111111-1111-1111-1111-111111111111")
                                        .claim("role", ROLE_ADMIN))
                                .authorities(new SimpleGrantedAuthority("ROLE_" + ROLE_ADMIN)))
                        .contentType(APPLICATION_JSON)
                        .content(nhanvienRequest()))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("passwordHash"))))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("$2a$"))));
    }

    private String validLichDatRequest() {
        return """
                {
                  "nhanvienId": "11111111-1111-1111-1111-111111111111",
                  "loaisanId": "22222222-2222-2222-2222-222222222222",
                  "startTime": "2026-06-05T18:00:00",
                  "endTime": "2026-06-05T20:00:00",
                  "depositAmount": 0
                }
                """;
    }

    private String loaisanRequest() {
        return """
                {
                  "code": "A09",
                  "basePricePerHour": 100000,
                  "locationNote": "demo",
                  "status": "SAN_SONG"
                }
                """;
    }

    private String nhanvienRequest() {
        return """
                {
                  "fullName": "New Cashier",
                  "username": "newcashier",
                  "password": "secret",
                  "role": "THU_NGAN",
                  "status": "ACTIVE"
                }
                """;
    }
}


