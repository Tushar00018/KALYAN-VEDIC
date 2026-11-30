package com.booking.booking_service.dto;

import com.booking.booking_service.enums.BookingStatus;
import com.booking.booking_service.enums.EventType;
import com.booking.booking_service.enums.PaymentProvider;
import com.booking.booking_service.enums.PaymentStatus;
import com.booking.booking_service.model.Booking;
import com.booking.booking_service.model.BookingAddonItem;
import com.booking.booking_service.model.Payment;
import com.booking.booking_service.model.Refund;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {
    private String id;
    private String bookingReference;
    private String userId;
    private String hallId;
    private String hallName;
    private String hallAddress;
    private EventType eventType;
    private LocalDate eventDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private int guestCount;
    private BookingStatus status;
    private BigDecimal baseHallAmount;
    private BigDecimal addonsAmount;
    private BigDecimal taxAmount;
    private BigDecimal totalAmount;
    private String currency;
    private Instant expiresAt;
    private String contactName;
    private String contactPhone;
    private String contactEmail;
    private String notes;
    private String cancellationReason;
    private Instant cancelledAt;
    private Instant createdAt;
    private List<AddonResponse> addons;
    private PaymentInfo payment;
    private List<RefundInfo> refunds;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddonResponse {
        private String id;
        private String serviceId;
        private String serviceName;
        private String serviceType;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalPrice;

        public static AddonResponse fromEntity(BookingAddonItem item) {
            return AddonResponse.builder()
                    .id(item.getId())
                    .serviceId(item.getServiceId())
                    .serviceName(item.getServiceName())
                    .serviceType(item.getServiceType())
                    .quantity(item.getQuantity())
                    .unitPrice(item.getUnitPrice())
                    .totalPrice(item.getTotalPrice())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentInfo {
        private String paymentId;
        private PaymentProvider gatewayProvider;
        private String gatewayOrderId;
        private String gatewayPaymentId;
        private String checkoutKeyId;
        private BigDecimal amount;
        private String currency;
        private PaymentStatus status;
        private String failureReason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RefundInfo {
        private String id;
        private String gatewayRefundId;
        private BigDecimal amount;
        private String reason;
        private String status;
        private Instant createdAt;

        public static RefundInfo fromEntity(Refund r) {
            return RefundInfo.builder()
                    .id(r.getId())
                    .gatewayRefundId(r.getGatewayRefundId())
                    .amount(r.getAmount())
                    .reason(r.getReason())
                    .status(r.getStatus().name())
                    .createdAt(r.getCreatedAt())
                    .build();
        }
    }

    public static BookingResponse from(Booking booking, Payment latestPayment, String checkoutKeyId, List<Refund> refunds) {
        PaymentInfo paymentInfo = latestPayment == null ? null : PaymentInfo.builder()
                .paymentId(latestPayment.getId())
                .gatewayProvider(latestPayment.getGatewayProvider())
                .gatewayOrderId(latestPayment.getGatewayOrderId())
                .gatewayPaymentId(latestPayment.getGatewayPaymentId())
                .checkoutKeyId(checkoutKeyId)
                .amount(latestPayment.getAmount())
                .currency(latestPayment.getCurrency())
                .status(latestPayment.getStatus())
                .failureReason(latestPayment.getFailureReason())
                .build();

        return BookingResponse.builder()
                .id(booking.getId())
                .bookingReference(booking.getBookingReference())
                .userId(booking.getUserId())
                .hallId(booking.getHallId())
                .hallName(booking.getHallName())
                .hallAddress(booking.getHallAddress())
                .eventType(booking.getEventType())
                .eventDate(booking.getEventDate())
                .startTime(booking.getStartTime())
                .endTime(booking.getEndTime())
                .guestCount(booking.getGuestCount())
                .status(booking.getStatus())
                .baseHallAmount(booking.getBaseHallAmount())
                .addonsAmount(booking.getAddonsAmount())
                .taxAmount(booking.getTaxAmount())
                .totalAmount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .expiresAt(booking.getExpiresAt())
                .contactName(booking.getContactName())
                .contactPhone(booking.getContactPhone())
                .contactEmail(booking.getContactEmail())
                .notes(booking.getNotes())
                .cancellationReason(booking.getCancellationReason())
                .cancelledAt(booking.getCancelledAt())
                .createdAt(booking.getCreatedAt())
                .addons(booking.getAddons().stream().map(AddonResponse::fromEntity).toList())
                .payment(paymentInfo)
                .refunds(refunds == null ? List.of() : refunds.stream().map(RefundInfo::fromEntity).toList())
                .build();
    }
}
