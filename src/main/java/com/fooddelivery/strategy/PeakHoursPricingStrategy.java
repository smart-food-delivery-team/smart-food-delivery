package com.fooddelivery.strategy;

import java.math.BigDecimal;

public class PeakHoursPricingStrategy implements PricingStrategy {

    private final TimeProvider timeProvider;
    private final BigDecimal peakSurcharge;

    public PeakHoursPricingStrategy(
            TimeProvider timeProvider,
            BigDecimal peakSurcharge) {

        if (timeProvider == null) {
            throw new IllegalArgumentException(
                    "Time provider is required.");
        }

        if (peakSurcharge == null || peakSurcharge.signum() < 0) {
            throw new IllegalArgumentException(
                    "Peak surcharge must not be null or negative.");
        }

        this.timeProvider = timeProvider;
        this.peakSurcharge = peakSurcharge;
    }

    @Override
    public BigDecimal applyPricing(
            BigDecimal subtotal,
            BigDecimal deliveryFee) {

        if (subtotal == null || deliveryFee == null) {
            throw new IllegalArgumentException(
                    "Subtotal and delivery fee are required.");
        }

        if (subtotal.signum() < 0 || deliveryFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Subtotal and delivery fee must not be negative.");
        }

        int currentHour = timeProvider.getCurrentHour();

        if (currentHour < 0 || currentHour > 23) {
            throw new IllegalArgumentException(
                    "Current hour must be between 0 and 23.");
        }

        boolean isPeakHour =
                (currentHour >= 12 && currentHour <= 14)
                || (currentHour >= 18 && currentHour <= 21);

        BigDecimal total = subtotal.add(deliveryFee);

        if (isPeakHour) {
            total = total.add(peakSurcharge);
        }

        return total;
    }
}