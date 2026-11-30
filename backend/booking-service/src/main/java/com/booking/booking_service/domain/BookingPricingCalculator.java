package com.booking.booking_service.domain;

import com.booking.booking_service.dto.CreateBookingRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
public class BookingPricingCalculator {

    private final BigDecimal taxRate;

    public BookingPricingCalculator(@Value("${app.booking.tax-rate:0.18}") BigDecimal taxRate) {
        this.taxRate = taxRate;
    }

    public record PriceBreakdown(
            BigDecimal baseHallAmount,
            BigDecimal addonsAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount
    ) {}

    public PriceBreakdown calculate(
            BigDecimal hourlyRate,
            LocalTime startTime,
            LocalTime endTime,
            List<CreateBookingRequest.AddonRequest> addons
    ) {
        long minutes = Duration.between(startTime, endTime).toMinutes();
        BigDecimal hours = BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        BigDecimal baseAmount = hourlyRate.multiply(hours).setScale(2, RoundingMode.HALF_UP);

        BigDecimal addonsTotal = BigDecimal.ZERO;
        if (addons != null) {
            for (var addon : addons) {
                BigDecimal line = addon.getUnitPrice()
                        .multiply(BigDecimal.valueOf(addon.getQuantity()))
                        .setScale(2, RoundingMode.HALF_UP);
                addonsTotal = addonsTotal.add(line);
            }
        }

        BigDecimal subtotal = baseAmount.add(addonsTotal);
        BigDecimal tax = subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);
        return new PriceBreakdown(baseAmount, addonsTotal, tax, total);
    }

    /**
     * Policy-based refund calculation:
     * - >= 72h before event start: 100% refund
     * - 24h to <72h before event start: 50% refund
     * - < 24h before event start: 0% refund
     */
    public BigDecimal calculateRefundAmount(BigDecimal paidAmount, LocalDate eventDate, LocalTime startTime, Instant now) {
        if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        Instant eventStart = eventDate.atTime(startTime).toInstant(ZoneOffset.UTC);
        long hoursUntilEvent = Duration.between(now, eventStart).toHours();
        if (hoursUntilEvent >= 72) {
            return paidAmount.setScale(2, RoundingMode.HALF_UP);
        }
        if (hoursUntilEvent >= 24) {
            return paidAmount.multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
