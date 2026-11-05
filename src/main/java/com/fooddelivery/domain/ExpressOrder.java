package com.fooddelivery.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class ExpressOrder extends Order {

    private final BigDecimal expressFee;

    public ExpressOrder(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            BigDecimal expressFee) {

        this(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                2.0,
                new DistanceBasedDeliveryFeeStrategy(),
                expressFee);
    }

    public ExpressOrder(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            double distanceKm,
            DeliveryFeeStrategy deliveryFeeStrategy,
            BigDecimal expressFee) {

        this(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                distanceKm,
                deliveryFeeStrategy,
                expressFee,
                new PricingStrategy.RegularPricingStrategy());
    }

    public ExpressOrder(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            double distanceKm,
            DeliveryFeeStrategy deliveryFeeStrategy,
            BigDecimal expressFee,
            PricingStrategy basePricingStrategy) {

        super(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                distanceKm,
                deliveryFeeStrategy,
                combinePricing(basePricingStrategy, expressFee));

        this.expressFee = validateExpressFee(expressFee);
    }

    private static PricingStrategy combinePricing(
            PricingStrategy basePricingStrategy,
            BigDecimal expressFee) {

        if (basePricingStrategy == null) {
            throw new IllegalArgumentException(
                    "Base pricing strategy is required.");
        }

        BigDecimal validExpressFee =
                validateExpressFee(expressFee);

        return (subtotal, deliveryFee) -> {
            BigDecimal baseTotal =
                    basePricingStrategy.applyPricing(
                            subtotal, deliveryFee);

            if (baseTotal == null || baseTotal.signum() < 0) {
                throw new IllegalArgumentException(
                        "Base total must not be null or negative.");
            }

            return baseTotal.add(validExpressFee);
        };
    }

    private static BigDecimal validateExpressFee(BigDecimal fee) {
        if (fee == null || fee.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Express fee must be greater than zero.");
        }

        try {
            return fee.setScale(2, RoundingMode.UNNECESSARY);

        } catch (ArithmeticException error) {
            throw new IllegalArgumentException(
                    "Express fee must have at most two decimal places.");
        }
    }

    public BigDecimal getExpressFee() {
        return expressFee;
    }

    @Override
    public OrderType getOrderType() {
        return OrderType.EXPRESS;
    }
}