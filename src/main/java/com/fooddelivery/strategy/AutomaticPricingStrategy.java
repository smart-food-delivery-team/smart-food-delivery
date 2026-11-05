package com.fooddelivery.strategy;

import java.math.BigDecimal;
import java.time.LocalTime;

public class AutomaticPricingStrategy implements PricingStrategy {

    private final PricingStrategy discountStrategy;
    private final PricingStrategy peakHoursStrategy;

    public AutomaticPricingStrategy() {
        this(() -> LocalTime.now().getHour());
    }

    public AutomaticPricingStrategy(TimeProvider timeProvider) {
        discountStrategy =
                new PricingStrategy.DiscountPricingStrategy(
                        new BigDecimal("5.00"),
                        new BigDecimal("30.00"));

        peakHoursStrategy = new PeakHoursPricingStrategy(
                timeProvider,
                new BigDecimal("5.00"));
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

        BigDecimal discountedSubtotal =
                discountStrategy.applyPricing(
                        subtotal,
                        BigDecimal.ZERO);

        return peakHoursStrategy.applyPricing(
                discountedSubtotal,
                deliveryFee);
    }
}