package com.fooddelivery.strategy;

import java.math.BigDecimal;

public class PeakHoursPricingStrategy implements PricingStrategy {
    private final TimeProvider timeProvider;
    private final BigDecimal peakSurcharge;

    public PeakHoursPricingStrategy(TimeProvider timeProvider, BigDecimal peakSurcharge) {
        this.timeProvider = timeProvider;
        this.peakSurcharge = peakSurcharge;
    }

    @Override
    public BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee) {
        BigDecimal baseTotal = subtotal.add(deliveryFee);
        int currentHour = timeProvider.getCurrentHour();
        boolean isPeakHour = (currentHour >= 12 && currentHour <= 14) || (currentHour >= 18 && currentHour <= 21);

        if (isPeakHour) {
            return baseTotal.add(peakSurcharge);
        }
        return baseTotal;
    }
}