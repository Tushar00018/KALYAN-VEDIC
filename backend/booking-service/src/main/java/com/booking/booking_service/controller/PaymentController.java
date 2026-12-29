package com.booking.booking_service.controller;

import com.booking.booking_service.dto.BookingResponse;
import com.booking.booking_service.dto.VerifyPaymentRequest;
import com.booking.booking_service.filter.RequestIdentityResolver;
import com.booking.booking_service.service.BookingService;
import com.common.common_module.resilience.CircuitBreakerExecutor;
import com.common.common_module.response.ApiResponse;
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
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Idempotent payment verification, retry, and Razorpay/Sandbox webhooks")
public class PaymentController {

    private final BookingService bookingService;
    private final RequestIdentityResolver identityResolver;
    private final CircuitBreakerExecutor circuitBreakerExecutor;

    @Operation(summary = "Verify payment signature and confirm booking atomically")
    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<BookingResponse>> verifyPayment(
            HttpServletRequest request,
            @Valid @RequestBody VerifyPaymentRequest verifyRequest
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        return circuitBreakerExecutor.execute(
                "paymentVerification",
                () -> {
                    BookingResponse result = bookingService.verifyAndConfirmPayment(verifyRequest, identity.userId());
                    return ResponseEntity.ok(ApiResponse.<BookingResponse>builder()
                            .success(true)
                            .message("Payment processed")
                            .data(result)
                            .build());
                },
                ex -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.<BookingResponse>builder()
                        .success(false)
                        .message("Payment verification is temporarily unavailable. Please try again shortly.")
                        .build())
        );
    }

    @Operation(summary = "Create a new payment order for retrying a failed/pending booking")
    @PostMapping("/{bookingId}/retry")
    public ResponseEntity<ApiResponse<BookingResponse>> retryPayment(
            HttpServletRequest request,
            @PathVariable String bookingId,
            @RequestHeader(value = Constants.HEADER_IDEMPOTENCY_KEY, required = false) String idempotencyKey
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        BookingResponse result = bookingService.retryPaymentOrder(bookingId, identity.userId(), idempotencyKey);
        return ResponseEntity.ok(ApiResponse.<BookingResponse>builder()
                .success(true)
                .message("New payment order created")
                .data(result)
                .build());
    }

    @Operation(summary = "Razorpay/Sandbox webhook endpoint with HMAC signature verification")
    @PostMapping("/webhook/razorpay")
    public ResponseEntity<ApiResponse<Void>> razorpayWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature
    ) {
        bookingService.handleRazorpayWebhook(payload, signature);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Webhook processed")
                .build());
    }
}
