package com.booking.booking_service.dto;

import com.booking.booking_service.enums.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateBookingRequest {

    @NotBlank(message = "Hall ID is required")
    private String hallId;

    @NotBlank(message = "Hall name is required")
    private String hallName;

    private String hallAddress;

    @NotNull(message = "Hall hourly rate is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Hourly rate must be positive")
    private BigDecimal hallHourlyRate;

    @NotNull(message = "Event type is required")
    private EventType eventType;

    @NotNull(message = "Event date is required")
    @FutureOrPresent(message = "Event date cannot be in the past")
    private LocalDate eventDate;

    @NotNull(message = "Start time is required")
    private LocalTime startTime;

    @NotNull(message = "End time is required")
    private LocalTime endTime;

    @Min(value = 1, message = "Guest count must be at least 1")
    @Max(value = 50000, message = "Guest count exceeds maximum limit")
    private int guestCount;

    @NotBlank(message = "Contact name is required")
    @Size(max = 120)
    private String contactName;

    @NotBlank(message = "Contact phone is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Invalid contact phone")
    private String contactPhone;

    @NotBlank(message = "Contact email is required")
    @Email(message = "Invalid contact email")
    private String contactEmail;

    @Size(max = 500)
    private String notes;

    @Valid
    private List<AddonRequest> addons;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddonRequest {
        @NotBlank(message = "Addon service ID is required")
        private String serviceId;
        @NotBlank(message = "Addon service name is required")
        private String serviceName;
        private String serviceType;
        @Min(value = 1, message = "Addon quantity must be at least 1")
        @Max(value = 100)
        private int quantity;
        @NotNull
        @DecimalMin(value = "0.0")
        private BigDecimal unitPrice;
    }
}
