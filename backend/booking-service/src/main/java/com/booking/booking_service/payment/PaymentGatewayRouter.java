package com.booking.booking_service.payment;

import com.booking.booking_service.enums.PaymentProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class PaymentGatewayRouter {

    private final Map<PaymentProvider, PaymentGatewayStrategy> strategies = new EnumMap<>(PaymentProvider.class);
    private final PaymentProvider configuredProvider;

    public PaymentGatewayRouter(
            List<PaymentGatewayStrategy> strategyList,
            @Value("${app.payment.provider:SANDBOX}") String providerName
    ) {
        for (PaymentGatewayStrategy s : strategyList) {
            strategies.put(s.provider(), s);
        }
        PaymentProvider parsed;
        try {
            parsed = PaymentProvider.valueOf(providerName.trim().toUpperCase());
        } catch (Exception ex) {
            parsed = PaymentProvider.SANDBOX;
        }
        this.configuredProvider = parsed;
    }

    public PaymentGatewayStrategy activeGateway() {
        PaymentGatewayStrategy selected = strategies.get(configuredProvider);
        if (selected != null && selected.isConfigured()) {
            return selected;
        }
        log.info("Configured payment provider {} is not configured; using free SANDBOX provider", configuredProvider);
        return strategies.get(PaymentProvider.SANDBOX);
    }

    public PaymentGatewayStrategy forProvider(PaymentProvider provider) {
        PaymentGatewayStrategy strategy = strategies.get(provider);
        if (strategy != null && strategy.isConfigured()) {
            return strategy;
        }
        return strategies.get(PaymentProvider.SANDBOX);
    }
}
