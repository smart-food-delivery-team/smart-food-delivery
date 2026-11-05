package com.fooddelivery.strategy;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class AutomaticPricingStrategyTest {

    private TimeProvider timeProvider;
    private AutomaticPricingStrategy pricingStrategy;

    @BeforeEach
    void setUp() {
        timeProvider = mock(TimeProvider.class);

        pricingStrategy =
                new AutomaticPricingStrategy(timeProvider);
    }

    private void assertMoney(
            String expected,
            BigDecimal actual) {

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void regularHoursWithoutDiscount() {
        when(timeProvider.getCurrentHour()).thenReturn(10);

        BigDecimal total = pricingStrategy.applyPricing(
                new BigDecimal("20.00"),
                new BigDecimal("5.00"));

        assertMoney("25.00", total);

        verify(timeProvider).getCurrentHour();
    }

    @Test
    void discountAppliesAtMinimumSubtotal() {
        when(timeProvider.getCurrentHour()).thenReturn(10);

        BigDecimal total = pricingStrategy.applyPricing(
                new BigDecimal("30.00"),
                new BigDecimal("5.00"));

        assertMoney("30.00", total);
    }

    @Test
    void deliveryFeeDoesNotQualifyOrderForDiscount() {
        when(timeProvider.getCurrentHour()).thenReturn(10);

        BigDecimal total = pricingStrategy.applyPricing(
                new BigDecimal("29.99"),
                new BigDecimal("5.00"));

        assertMoney("34.99", total);
    }

    @Test
    void peakHoursAddSurchargeWithoutDiscount() {
        when(timeProvider.getCurrentHour()).thenReturn(19);

        BigDecimal total = pricingStrategy.applyPricing(
                new BigDecimal("20.00"),
                new BigDecimal("5.00"));

        assertMoney("30.00", total);
    }

    @Test
    void discountAndPeakSurchargeApplyTogether() {
        when(timeProvider.getCurrentHour()).thenReturn(19);

        BigDecimal total = pricingStrategy.applyPricing(
                new BigDecimal("40.00"),
                new BigDecimal("5.00"));

        assertMoney("45.00", total);
    }

    @Test
    void peakHourBoundariesAreAppliedCorrectly() {
        int[] hours = {
                11, 12, 14, 15,
                17, 18, 21, 22
        };

        String[] expectedTotals = {
                "25.00", "30.00", "30.00", "25.00",
                "25.00", "30.00", "30.00", "25.00"
        };

        for (int index = 0; index < hours.length; index++) {
            when(timeProvider.getCurrentHour())
                    .thenReturn(hours[index]);

            BigDecimal total = pricingStrategy.applyPricing(
                    new BigDecimal("20.00"),
                    new BigDecimal("5.00"));

            assertEquals(
                    0,
                    new BigDecimal(expectedTotals[index])
                            .compareTo(total),
                    "Incorrect total at hour " + hours[index]);
        }
    }

    @Test
    void nullAmountsAreRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> pricingStrategy.applyPricing(
                        null, new BigDecimal("5.00")));

        assertThrows(
                IllegalArgumentException.class,
                () -> pricingStrategy.applyPricing(
                        new BigDecimal("20.00"), null));

        verifyNoInteractions(timeProvider);
    }

    @Test
    void negativeAmountsAreRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> pricingStrategy.applyPricing(
                        new BigDecimal("-1.00"),
                        new BigDecimal("5.00")));

        assertThrows(
                IllegalArgumentException.class,
                () -> pricingStrategy.applyPricing(
                        new BigDecimal("20.00"),
                        new BigDecimal("-1.00")));

        verifyNoInteractions(timeProvider);
    }
}