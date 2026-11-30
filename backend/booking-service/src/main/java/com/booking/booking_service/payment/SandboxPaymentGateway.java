package com.booking.booking_service.payment;

import com.booking.booking_service.enums.PaymentProvider;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Zero-cost local/test PaymentGatewayStrategy implementation simulating
 * Razorpay-compatible order creation, HMAC-SHA256 signature verification, and refunds.
 */
@Component
public class SandboxPaymentGateway implements PaymentGatewayStrategy {

    private static final String SANDBOX_KEY_ID = "rzp_test_kalyan_sandbox";
    private static final String SANDBOX_SECRET = "kalyan_vedic_sandbox_secret_key_2026";

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.SANDBOX;
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public GatewayOrder createOrder(String receipt, BigDecimal amount, String currency) {
        String orderId = "order_sbx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        return new GatewayOrder(orderId, SANDBOX_KEY_ID, PaymentProvider.SANDBOX);
    }

    @Override
    public boolean verifySignature(String orderId, String paymentId, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }
        if ("SANDBOX_FAIL".equalsIgnoreCase(signature)) {
            return false;
        }
        if ("SANDBOX_VERIFIED".equals(signature)) {
            return true;
        }
        String expected = hmacSha256(orderId + "|" + paymentId, SANDBOX_SECRET);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }
        String expected = hmacSha256(payload, SANDBOX_SECRET);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public GatewayRefund refund(String paymentId, BigDecimal amount, String reason) {
        String refundId = "rfnd_sbx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        return new GatewayRefund(refundId, true);
    }

    public static String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256", e);
        }
    }
}
