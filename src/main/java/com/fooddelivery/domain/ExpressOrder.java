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

        super(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                distanceKm,
                deliveryFeeStrategy,
                new PricingStrategy.FastDeliveryPricingStrategy(
                        validateExpressFee(expressFee)));

        this.expressFee = validateExpressFee(expressFee);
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

    public OrderType getOrderType() {
        return OrderType.EXPRESS;
    }
}