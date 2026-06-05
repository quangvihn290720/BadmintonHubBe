package com.badmintonhub.adapter.in.web.booking;

import com.badmintonhub.adapter.in.web.shared.GlobalExceptionHandler;
import com.badmintonhub.application.booking.port.in.AddBookingServiceItemUseCase;
import com.badmintonhub.application.booking.port.in.ApplyPromotionUseCase;
import com.badmintonhub.application.booking.port.in.CancelBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckInBookingUseCase;
import com.badmintonhub.application.booking.port.in.CheckOutBookingUseCase;
import com.badmintonhub.application.booking.port.in.CreateBookingUseCase;
import com.badmintonhub.application.booking.result.BookingStatusResult;
import com.badmintonhub.application.booking.result.CreateBookingResult;
import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;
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

@WebMvcTest(BookingController.class)
@Import({BookingController.class, GlobalExceptionHandler.class})
class BookingControllerTest {

    private static final UUID BOOKING_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final String BOOKING_CODE = "BK-20260605-180000000-ABC123";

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

    @SpringBootConfiguration
    static class TestApplication {
    }

    @Test
    void createBookingShouldReturnCreatedBooking() throws Exception {
        when(createBookingUseCase.createBooking(any())).thenReturn(new CreateBookingResult(
                new BookingId(BOOKING_ID),
                BOOKING_CODE,
                BookingStatus.PENDING_DEPOSIT
        ));

        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": "11111111-1111-1111-1111-111111111111",
                                  "courtId": "22222222-2222-2222-2222-222222222222",
                                  "startTime": "2026-06-05T18:00:00",
                                  "endTime": "2026-06-05T20:00:00",
                                  "depositAmount": 0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.bookingId").value(BOOKING_ID.toString()))
                .andExpect(jsonPath("$.data.bookingCode").value(BOOKING_CODE))
                .andExpect(jsonPath("$.data.status").value("PENDING_DEPOSIT"));
    }

    @Test
    void checkInBookingShouldReturnPlayingStatus() throws Exception {
        when(checkInBookingUseCase.checkIn(any())).thenReturn(new BookingStatusResult(
                new BookingId(BOOKING_ID),
                BOOKING_CODE,
                BookingStatus.PLAYING
        ));

        mockMvc.perform(post("/api/v1/bookings/{bookingId}/check-in", BOOKING_ID)
                        .principal(() -> "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.bookingId").value(BOOKING_ID.toString()))
                .andExpect(jsonPath("$.data.status").value("PLAYING"));
    }

    @Test
    void createBookingShouldReturnValidationErrorWhenEmployeeIdMissing() throws Exception {
        mockMvc.perform(post("/api/v1/bookings")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "courtId": "22222222-2222-2222-2222-222222222222",
                                  "startTime": "2026-06-05T18:00:00",
                                  "endTime": "2026-06-05T20:00:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
