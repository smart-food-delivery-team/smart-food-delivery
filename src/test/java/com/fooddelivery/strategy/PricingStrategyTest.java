package com.fooddelivery.strategy;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

public class PricingStrategyTest {

    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void regularPricingIncludesDeliveryFee() {
        PricingStrategy strategy =
                new PricingStrategy.RegularPricingStrategy();

        BigDecimal total = strategy.applyPricing(
                new BigDecimal("20.00"),
                new BigDecimal("10.00"));

        assertAmount("30.00", total);
    }

    @Test
    void fastDeliveryAddsExpressFee() {
        PricingStrategy strategy =
                new PricingStrategy.FastDeliveryPricingStrategy(
                        new BigDecimal("3.00"));

        BigDecimal total = strategy.applyPricing(
                new BigDecimal("20.00"),
                new BigDecimal("10.00"));

        assertAmount("33.00", total);
    }

    @Test
    void largeDiscountDoesNotMakeFoodSubtotalNegative() {
        PricingStrategy strategy =
                new PricingStrategy.DiscountPricingStrategy(
                        new BigDecimal("50.00"),
                        BigDecimal.ZERO);

        BigDecimal total = strategy.applyPricing(
                new BigDecimal("20.00"),
                new BigDecimal("10.00"));

        assertAmount("10.00", total);
    }

    @Test
    void discountAppliesAtMinimumSubtotal() {
        PricingStrategy strategy =
                new PricingStrategy.DiscountPricingStrategy(
                        new BigDecimal("5.00"),
                        new BigDecimal("30.00"));

        BigDecimal total = strategy.applyPricing(
                new BigDecimal("30.00"),
                new BigDecimal("10.00"));

        assertAmount("35.00", total);
    }

    @Test
    void discountDoesNotApplyBelowMinimumSubtotal() {
        PricingStrategy strategy =
                new PricingStrategy.DiscountPricingStrategy(
                        new BigDecimal("5.00"),
                        new BigDecimal("30.00"));

        BigDecimal total = strategy.applyPricing(
                new BigDecimal("29.99"),
                new BigDecimal("10.00"));

        assertAmount("39.99", total);
    }

    @Test
    void negativeDiscountIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new PricingStrategy.DiscountPricingStrategy(
                        new BigDecimal("-5.00"),
                        BigDecimal.ZERO));
    }
}