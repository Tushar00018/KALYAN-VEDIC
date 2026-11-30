package com.booking.booking_service.payment;

import com.booking.booking_service.enums.PaymentProvider;

import java.math.BigDecimal;

public interface PaymentGatewayStrategy {

    record GatewayOrder(String orderId, String checkoutKeyId, PaymentProvider provider) {}
    record GatewayRefund(String refundId, boolean processed) {}

    PaymentProvider provider();

    boolean isConfigured();

    GatewayOrder createOrder(String receipt, BigDecimal amount, String currency);

    boolean verifySignature(String orderId, String paymentId, String signature);

    boolean verifyWebhookSignature(String payload, String signature);

    GatewayRefund refund(String paymentId, BigDecimal amount, String reason);
}
