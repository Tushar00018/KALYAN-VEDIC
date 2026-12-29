package com.booking.booking_service.payment;

import com.booking.booking_service.enums.PaymentProvider;
import com.common.common_module.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;

/**
 * Razorpay Test-Mode / Standard REST Adapter using Spring's auto-configured RestClient.Builder
 * (preserving Micrometer Observation / OpenTelemetry client spans) with bounded timeouts
 * and standard HMAC-SHA256 signature verification.
 */
@Slf4j
@Component
public class RazorpayPaymentGateway implements PaymentGatewayStrategy {

    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public RazorpayPaymentGateway(
            String keyId,
            String keySecret,
            String webhookSecret,
            String baseUrl,
            ObjectMapper objectMapper
    ) {
        this(keyId, keySecret, webhookSecret, baseUrl, objectMapper, null);
    }

    @Autowired
    public RazorpayPaymentGateway(
            @Value("${app.payment.razorpay.key-id:}") String keyId,
            @Value("${app.payment.razorpay.key-secret:}") String keySecret,
            @Value("${app.payment.razorpay.webhook-secret:}") String webhookSecret,
            @Value("${app.payment.razorpay.base-url:https://api.razorpay.com/v1}") String baseUrl,
            ObjectMapper objectMapper,
            ObjectProvider<RestClient.Builder> restClientBuilderProvider
    ) {
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(8000);
        RestClient.Builder builder = (restClientBuilderProvider != null)
                ? restClientBuilderProvider.getIfAvailable(RestClient::builder)
                : RestClient.builder();
        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public PaymentProvider provider() {
        return PaymentProvider.RAZORPAY;
    }

    @Override
    public boolean isConfigured() {
        return keyId != null && !keyId.isBlank() && keySecret != null && !keySecret.isBlank();
    }

    @Override
    public GatewayOrder createOrder(String receipt, BigDecimal amount, String currency) {
        if (!isConfigured()) {
            throw new BusinessException("PAYMENT_CONFIG_ERROR", "Razorpay keys are not configured", 500);
        }
        long amountPaise = amount.multiply(BigDecimal.valueOf(100)).longValue();
        Map<String, Object> body = Map.of(
                "amount", amountPaise,
                "currency", currency,
                "receipt", receipt
        );

        String authHeader = "Basic " + Base64.getEncoder()
                .encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));

        try {
            String responseJson = restClient.post()
                    .uri("/orders")
                    .header("Authorization", authHeader)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseJson);
            String orderId = root.path("id").asText();
            if (orderId == null || orderId.isBlank()) {
                throw new BusinessException("PAYMENT_GATEWAY_ERROR", "Invalid order response from Razorpay", 502);
            }
            return new GatewayOrder(orderId, keyId, PaymentProvider.RAZORPAY);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Razorpay createOrder failed for receipt={}: {}", receipt, ex.getMessage());
            throw new BusinessException("PAYMENT_GATEWAY_UNAVAILABLE", "Payment gateway unavailable; please retry", 502);
        }
    }

    @Override
    public boolean verifySignature(String orderId, String paymentId, String signature) {
        if (!isConfigured() || signature == null || signature.isBlank()) {
            return false;
        }
        String expected = SandboxPaymentGateway.hmacSha256(orderId + "|" + paymentId, keySecret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        String secret = (webhookSecret != null && !webhookSecret.isBlank()) ? webhookSecret : keySecret;
        if (secret == null || secret.isBlank() || signature == null || signature.isBlank()) {
            return false;
        }
        String expected = SandboxPaymentGateway.hmacSha256(payload, secret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    public GatewayRefund refund(String paymentId, BigDecimal amount, String reason) {
        if (!isConfigured() || paymentId == null || paymentId.isBlank()) {
            return new GatewayRefund("rfnd_manual_" + System.currentTimeMillis(), false);
        }
        long amountPaise = amount.multiply(BigDecimal.valueOf(100)).longValue();
        String authHeader = "Basic " + Base64.getEncoder()
                .encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
        try {
            String responseJson = restClient.post()
                    .uri("/payments/" + paymentId + "/refund")
                    .header("Authorization", authHeader)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("amount", amountPaise))
                    .retrieve()
                    .body(String.class);
            JsonNode root = objectMapper.readTree(responseJson);
            return new GatewayRefund(root.path("id").asText("rfnd_rzp"), true);
        } catch (Exception ex) {
            log.error("Razorpay refund failed for paymentId={}: {}", paymentId, ex.getMessage());
            return new GatewayRefund("rfnd_pending_" + System.currentTimeMillis(), false);
        }
    }
}
