package com.fooddelivery.domain;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class ScheduledOrder extends Order {

    private final LocalDateTime scheduledDeliveryTime;

    public ScheduledOrder(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            LocalDateTime scheduledDeliveryTime) {

        this(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                2.0,
                new DistanceBasedDeliveryFeeStrategy(),
                new PricingStrategy.RegularPricingStrategy(),
                scheduledDeliveryTime,
                Clock.systemDefaultZone());
    }

    public ScheduledOrder(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            double distanceKm,
            DeliveryFeeStrategy deliveryFeeStrategy,
            PricingStrategy pricingStrategy,
            LocalDateTime scheduledDeliveryTime,
            Clock clock) {

        super(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                distanceKm,
                deliveryFeeStrategy,
                pricingStrategy);

        if (clock == null) {
            throw new IllegalArgumentException(
                    "Clock is required.");
        }

        if (scheduledDeliveryTime == null) {
            throw new IllegalArgumentException(
                    "Scheduled delivery time is required.");
        }

        LocalDateTime now = LocalDateTime.now(clock);

        if (!scheduledDeliveryTime.isAfter(now)) {
            throw new IllegalArgumentException(
                    "Scheduled delivery time must be in the future.");
        }

        this.scheduledDeliveryTime = scheduledDeliveryTime;
    }

    public LocalDateTime getScheduledDeliveryTime() {
        return scheduledDeliveryTime;
    }

    public OrderType getOrderType() {
        return OrderType.SCHEDULED;
    }
}