package com.fooddelivery.domain;

public class MotorcycleDriver extends Driver {

    public MotorcycleDriver(
            String id,
            String name,
            double x,
            double y,
            double speedKmh,
            double maxDeliveryDistanceKm,
            int maxOrderItems) {

        super(
                id,
                name,
                x,
                y,
                speedKmh,
                DriverType.MOTORCYCLE,
                maxDeliveryDistanceKm,
                maxOrderItems);
    }
}