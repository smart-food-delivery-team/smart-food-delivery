package com.fooddelivery.domain;

import java.util.List;

import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class StandardOrder extends Order {

    public StandardOrder(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress) {

        this(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                2.0,
                new DistanceBasedDeliveryFeeStrategy(),
                new PricingStrategy.RegularPricingStrategy());
    }

    public StandardOrder(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            double distanceKm,
            DeliveryFeeStrategy deliveryFeeStrategy,
            PricingStrategy pricingStrategy) {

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
    }

    public OrderType getOrderType() {
        return OrderType.STANDARD;
    }
}