package com.fooddelivery.domain;

public class CarDriver extends Driver {

    public CarDriver(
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
                DriverType.CAR,
                maxDeliveryDistanceKm,
                maxOrderItems);
    }
}