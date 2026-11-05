package com.fooddelivery.domain;

public class BicycleDriver extends Driver {

    public BicycleDriver(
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
                DriverType.BICYCLE,
                maxDeliveryDistanceKm,
                maxOrderItems);
    }
}