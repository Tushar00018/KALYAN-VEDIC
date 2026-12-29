package com.booking.booking_service.controller;

import com.booking.booking_service.dto.BookingResponse;
import com.booking.booking_service.dto.CancelBookingRequest;
import com.booking.booking_service.dto.CreateBookingRequest;
import com.booking.booking_service.enums.BookingStatus;
import com.booking.booking_service.filter.RequestIdentityResolver;
import com.booking.booking_service.service.BookingService;
import com.common.common_module.resilience.CircuitBreakerExecutor;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.PagedResponse;
import com.common.common_module.utility.Constants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/bookings", "/book"})
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Concurrent-safe hourly convention hall booking lifecycle")
public class BookingController {

    private final BookingService bookingService;
    private final RequestIdentityResolver identityResolver;
    private final CircuitBreakerExecutor circuitBreakerExecutor;

    @GetMapping
    public ResponseEntity<ApiResponse<String>> healthInfo() {
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .success(true)
                .message("Booking service active")
                .data("Kalyan Vedic Booking Service v1")
                .build());
    }

    @Operation(summary = "Create a tentative booking hold (requires Idempotency-Key)")
    @PostMapping
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            HttpServletRequest request,
            @RequestHeader(value = Constants.HEADER_IDEMPOTENCY_KEY, required = false) String idempotencyKey,
            @Valid @RequestBody CreateBookingRequest createRequest
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        return circuitBreakerExecutor.execute(
                "bookingCreation",
                () -> {
                    BookingResponse created = bookingService.createBooking(
                            createRequest, idempotencyKey, identity.userId(), identity.email(), identity.email());
                    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<BookingResponse>builder()
                            .success(true)
                            .message("Booking hold created; complete payment before expiration")
                            .data(created)
                            .build());
                },
                ex -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.<BookingResponse>builder()
                        .success(false)
                        .message("Booking service is temporarily unavailable. Please try again shortly.")
                        .build())
        );
    }

    @Operation(summary = "Get current authenticated user's booking history")
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<PagedResponse<BookingResponse>>> getMyBookings(
            HttpServletRequest request,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        return ResponseEntity.ok(ApiResponse.<PagedResponse<BookingResponse>>builder()
                .success(true)
                .message("Bookings fetched successfully")
                .data(bookingService.getUserBookings(identity.userId(), status, page, size))
                .build());
    }

    @Operation(summary = "Get booking details by ID (owner, provider, or admin)")
    @GetMapping("/{bookingId}")
    public ResponseEntity<ApiResponse<BookingResponse>> getBookingById(
            HttpServletRequest request,
            @PathVariable String bookingId
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        return ResponseEntity.ok(ApiResponse.<BookingResponse>builder()
                .success(true)
                .message("Booking fetched successfully")
                .data(bookingService.getBookingById(bookingId, identity.userId(), identity.role()))
                .build());
    }

    @Operation(summary = "Cancel a booking and trigger policy-based refund if paid")
    @PostMapping("/{bookingId}/cancel")
    public ResponseEntity<ApiResponse<BookingResponse>> cancelBooking(
            HttpServletRequest request,
            @PathVariable String bookingId,
            @Valid @RequestBody CancelBookingRequest cancelRequest
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        return ResponseEntity.ok(ApiResponse.<BookingResponse>builder()
                .success(true)
                .message("Booking cancelled successfully")
                .data(bookingService.cancelBooking(bookingId, identity.userId(), identity.role(), cancelRequest))
                .build());
    }

    @Operation(summary = "List bookings for a hall (Provider/Admin)")
    @GetMapping("/hall/{hallId}")
    public ResponseEntity<ApiResponse<PagedResponse<BookingResponse>>> getHallBookings(
            HttpServletRequest request,
            @PathVariable String hallId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        identityResolver.requireAdminOrProvider(request);
        return ResponseEntity.ok(ApiResponse.<PagedResponse<BookingResponse>>builder()
                .success(true)
                .message("Hall bookings fetched successfully")
                .data(bookingService.getHallBookings(hallId, page, size))
                .build());
    }

    @Operation(summary = "List all bookings across platform (Admin only)")
    @GetMapping("/admin/all")
    public ResponseEntity<ApiResponse<PagedResponse<BookingResponse>>> getAllBookings(
            HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        identityResolver.requireAdmin(request);
        return ResponseEntity.ok(ApiResponse.<PagedResponse<BookingResponse>>builder()
                .success(true)
                .message("All bookings fetched successfully")
                .data(bookingService.getAllBookings(page, size))
                .build());
    }
}
