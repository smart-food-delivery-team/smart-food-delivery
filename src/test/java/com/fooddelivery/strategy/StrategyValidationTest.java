package com.fooddelivery.strategy;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.Driver;

public class StrategyValidationTest {

    @Test
    void regularPricingRequiresBothAmounts() {
        PricingStrategy strategy =
                new PricingStrategy.RegularPricingStrategy();

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        null, BigDecimal.ONE));

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        BigDecimal.ONE, null));
    }

    @Test
    void expressPricingRejectsMissingFeeAndMissingAmounts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new PricingStrategy.FastDeliveryPricingStrategy(
                        null));

        PricingStrategy strategy =
                new PricingStrategy.FastDeliveryPricingStrategy(
                        BigDecimal.ONE);

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        null, BigDecimal.ONE));

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        BigDecimal.ONE, null));
    }

    @Test
    void discountRejectsInvalidConfigurationAndMissingAmounts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new PricingStrategy.DiscountPricingStrategy(
                        null, BigDecimal.ZERO));

        assertThrows(
                IllegalArgumentException.class,
                () -> new PricingStrategy.DiscountPricingStrategy(
                        BigDecimal.ONE,
                        BigDecimal.ONE.negate()));

        PricingStrategy strategy =
                new PricingStrategy.DiscountPricingStrategy(
                        BigDecimal.ONE, null);

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        null, BigDecimal.ONE));

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        BigDecimal.ONE, null));

        assertEquals(
                0,
                BigDecimal.ONE.compareTo(
                        strategy.applyPricing(
                                BigDecimal.ONE,
                                BigDecimal.ONE)));
    }

    @Test
    void peakPricingRejectsMissingTimeAndInvalidSurcharge() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new PeakHoursPricingStrategy(
                        null, BigDecimal.ONE));

        assertThrows(
                IllegalArgumentException.class,
                () -> new PeakHoursPricingStrategy(
                        () -> 10, null));

        assertThrows(
                IllegalArgumentException.class,
                () -> new PeakHoursPricingStrategy(
                        () -> 10,
                        BigDecimal.ONE.negate()));
    }

    @Test
    void peakPricingValidatesAmountsAndHourRange() {
        PricingStrategy strategy =
                new PeakHoursPricingStrategy(
                        () -> 10,
                        BigDecimal.ONE);

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        null, BigDecimal.ONE));

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        BigDecimal.ONE, null));

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        BigDecimal.ONE.negate(),
                        BigDecimal.ONE));

        assertThrows(
                IllegalArgumentException.class,
                () -> strategy.applyPricing(
                        BigDecimal.ONE,
                        BigDecimal.ONE.negate()));

        for (int hour : new int[] {-1, 24}) {
            PricingStrategy invalid =
                    new PeakHoursPricingStrategy(
                            () -> hour,
                            BigDecimal.ONE);

            assertThrows(
                    IllegalArgumentException.class,
                    () -> invalid.applyPricing(
                            BigDecimal.ONE,
                            BigDecimal.ONE));
        }
    }

    @Test
    void selectionStrategiesRejectMissingDriversAndNonFiniteCoordinates() {
        for (DriverSelectionStrategy strategy : List.of(
                new NearestDriverStrategy(),
                new FastestDriverStrategy())) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> strategy.selectDriver(
                            null, 0, 0));

            List<Driver> drivers = List.of(
                    new Driver(
                            "d1", "Ahmad", 0, 0, 30));

            assertThrows(
                    IllegalArgumentException.class,
                    () -> strategy.selectDriver(
                            drivers,
                            Double.NaN,
                            0));

            assertThrows(
                    IllegalArgumentException.class,
                    () -> strategy.selectDriver(
                            drivers,
                            0,
                            Double.POSITIVE_INFINITY));
        }
    }

    @Test
    void deliveryFeeRejectsNegativeDistance() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new DistanceBasedDeliveryFeeStrategy()
                        .calculateDeliveryFee(-1));
    }
}