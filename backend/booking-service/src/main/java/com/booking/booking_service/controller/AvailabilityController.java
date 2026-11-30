package com.booking.booking_service.controller;

import com.booking.booking_service.dto.AvailabilityCheckRequest;
import com.booking.booking_service.dto.AvailabilityResponse;
import com.booking.booking_service.service.BookingService;
import com.common.common_module.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;

@RestController
@RequestMapping("/api/v1/availability")
@RequiredArgsConstructor
@Tag(name = "Availability", description = "Convention hall hourly availability lookup and slot conflict checks")
public class AvailabilityController {

    private final BookingService bookingService;

    @Operation(summary = "Get booked/held time windows for a convention hall on a given date")
    @GetMapping("/{hallId}")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> getHallAvailability(
            @PathVariable String hallId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime
    ) {
        return ResponseEntity.ok(ApiResponse.<AvailabilityResponse>builder()
                .success(true)
                .message("Availability fetched successfully")
                .data(bookingService.getAvailability(hallId, date, startTime, endTime))
                .build());
    }

    @Operation(summary = "Verify whether an hourly time slot is available")
    @PostMapping("/check")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> checkSlot(@Valid @RequestBody AvailabilityCheckRequest request) {
        return ResponseEntity.ok(ApiResponse.<AvailabilityResponse>builder()
                .success(true)
                .message("Availability check completed")
                .data(bookingService.getAvailability(
                        request.getHallId(), request.getEventDate(), request.getStartTime(), request.getEndTime()))
                .build());
    }
}
