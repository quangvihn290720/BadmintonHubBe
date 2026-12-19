package com.badmintonhub.adapter.in.web.lichdat;

import com.badmintonhub.adapter.in.web.shared.GlobalExceptionHandler;
import com.badmintonhub.application.lichdat.port.in.AddChiTietDichVuUseCase;
import com.badmintonhub.application.lichdat.port.in.ApplyKhuyenMaiUseCase;
import com.badmintonhub.application.lichdat.port.in.CancelLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckInLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CheckOutLichDatUseCase;
import com.badmintonhub.application.lichdat.port.in.CreateLichDatUseCase;
import com.badmintonhub.application.lichdat.result.TrangThaiLichDatResult;
import com.badmintonhub.application.lichdat.result.CreateLichDatResult;
import com.badmintonhub.domain.lichdat.LichDatId;
import com.badmintonhub.domain.lichdat.TrangThaiLichDat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LichDatController.class)
@Import({LichDatController.class, GlobalExceptionHandler.class})
class LichDatControllerTest {

    private static final UUID BOOKING_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final String BOOKING_CODE = "BK-20260605-180000000-ABC123";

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

    @SpringBootConfiguration
    static class TestApplication {
    }

    @Test
    void createLichDatShouldReturnCreatedLichDat() throws Exception {
        when(createLichDatUseCase.createLichDat(any())).thenReturn(new CreateLichDatResult(
                new LichDatId(BOOKING_ID),
                BOOKING_CODE,
                TrangThaiLichDat.DA_COC
        ));

        mockMvc.perform(post("/api/v1/lichdats")
                        .principal(() -> "11111111-1111-1111-1111-111111111111")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "loaisanId": "22222222-2222-2222-2222-222222222222",
                                  "startTime": "2026-06-05T18:00:00",
                                  "endTime": "2026-06-05T20:00:00",
                                  "depositAmount": 0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.lichdatId").value(BOOKING_ID.toString()))
                .andExpect(jsonPath("$.data.lichdatCode").value(BOOKING_CODE))
                .andExpect(jsonPath("$.data.status").value("DA_COC"));
    }

    @Test
    void checkInLichDatShouldReturnPlayingStatus() throws Exception {
        when(checkInLichDatUseCase.checkIn(any())).thenReturn(new TrangThaiLichDatResult(
                new LichDatId(BOOKING_ID),
                BOOKING_CODE,
                TrangThaiLichDat.DANG_CHOI
        ));

        mockMvc.perform(post("/api/v1/lichdats/{lichdatId}/check-in", BOOKING_ID)
                        .principal(() -> "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.lichdatId").value(BOOKING_ID.toString()))
                .andExpect(jsonPath("$.data.status").value("DANG_CHOI"));
    }

    @Test
    void createLichDatShouldReturnUnauthorizedWhenPrincipalMissing() throws Exception {
        mockMvc.perform(post("/api/v1/lichdats")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "loaisanId": "22222222-2222-2222-2222-222222222222",
                                  "startTime": "2026-06-05T18:00:00",
                                  "endTime": "2026-06-05T20:00:00"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void malformedIdIsABadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/lichdats/{lichdatId}/check-in", "abc")
                        .principal(() -> "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void unknownPaymentMethodIsABadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/lichdats/{lichdatId}/cancel", BOOKING_ID)
                        .principal(() -> "11111111-1111-1111-1111-111111111111")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"reason": "x", "refundPhuongThuc": "BITCOIN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void unknownPathIsNotFound() throws Exception {
        mockMvc.perform(post("/api/v1/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }
}
