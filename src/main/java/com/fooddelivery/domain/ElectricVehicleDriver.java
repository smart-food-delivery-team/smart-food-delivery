package com.fooddelivery.domain;

public class ElectricVehicleDriver extends Driver {

    private final double remainingRangeKm;

    public ElectricVehicleDriver(
            String id,
            String name,
            double x,
            double y,
            double speedKmh,
            double maxDeliveryDistanceKm,
            int maxOrderItems,
            double remainingRangeKm) {

        super(
                id,
                name,
                x,
                y,
                speedKmh,
                DriverType.ELECTRIC_VEHICLE,
                maxDeliveryDistanceKm,
                maxOrderItems);

        if (!Double.isFinite(remainingRangeKm)
                || remainingRangeKm < 0) {

            throw new IllegalArgumentException(
                    "Remaining range must be finite and nonnegative.");
        }

        this.remainingRangeKm = remainingRangeKm;
    }

    public double getRemainingRangeKm() {
        return remainingRangeKm;
    }

    @Override
    public boolean canDeliver(
            double deliveryDistanceKm,
            int totalItemQuantity) {

        return super.canDeliver(
                deliveryDistanceKm, totalItemQuantity)
                && deliveryDistanceKm <= remainingRangeKm;
    }
}