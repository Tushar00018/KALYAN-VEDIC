package com.booking.booking_service.controller;

import com.booking.booking_service.dto.AvailabilityResponse;
import com.booking.booking_service.dto.BookingResponse;
import com.booking.booking_service.enums.BookingStatus;
import com.booking.booking_service.exceptions.GlobalExceptionHandler;
import com.booking.booking_service.filter.RequestIdentityResolver;
import com.booking.booking_service.service.BookingService;
import com.common.common_module.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AvailabilityController.class, BookingController.class}, properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import(GlobalExceptionHandler.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookingService bookingService;

    @MockitoBean
    private RequestIdentityResolver identityResolver;

    @Test
    void availabilityEndpointShouldReturnBookedWindows() throws Exception {
        when(bookingService.getAvailability(any(), any(), any(), any()))
                .thenReturn(AvailabilityResponse.builder()
                        .hallId("hall-1")
                        .eventDate(LocalDate.of(2026, 12, 15))
                        .available(true)
                        .message("Available")
                        .bookedWindows(List.of())
                        .build());

        mockMvc.perform(get("/api/v1/availability/hall-1").param("date", "2026-12-15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.available").value(true));
    }

    @Test
    void myBookingsShouldReturn401WhenUnauthenticated() throws Exception {
        when(identityResolver.requireAuthenticated(any())).thenThrow(new UnauthorizedException("Authentication required"));

        mockMvc.perform(get("/api/v1/bookings/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void getBookingByIdShouldReturnBookingForOwner() throws Exception {
        when(identityResolver.requireAuthenticated(any()))
                .thenReturn(new RequestIdentityResolver.Identity("u-1", "u1@example.com", "USER"));
        when(bookingService.getBookingById("b-1", "u-1", "USER"))
                .thenReturn(BookingResponse.builder()
                        .id("b-1")
                        .bookingReference("KV-20261215-ABC123")
                        .status(BookingStatus.CONFIRMED)
                        .build());

        mockMvc.perform(get("/api/v1/bookings/b-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));
    }
}
