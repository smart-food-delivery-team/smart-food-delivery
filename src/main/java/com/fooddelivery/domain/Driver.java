package com.fooddelivery.domain;

public class Driver {

    private final String id;
    private final String name;
    private final double x;
    private final double y;
    private final double speedKmh;

    private final DriverType type;
    private final double maxDeliveryDistanceKm;
    private final int maxOrderItems;

    private DriverStatus status;

    public Driver(
            String id,
            String name,
            double x,
            double y,
            double speedKmh) {

        this(
                id,
                name,
                x,
                y,
                speedKmh,
                DriverType.CAR,
                Double.MAX_VALUE,
                Integer.MAX_VALUE);
    }

    protected Driver(
            String id,
            String name,
            double x,
            double y,
            double speedKmh,
            DriverType type,
            double maxDeliveryDistanceKm,
            int maxOrderItems) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Driver ID is required.");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Driver name is required.");
        }

        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException(
                    "Driver coordinates must be finite numbers.");
        }

        if (!Double.isFinite(speedKmh) || speedKmh <= 0) {
            throw new IllegalArgumentException(
                    "Driver speed must be a valid positive number.");
        }

        if (type == null) {
            throw new IllegalArgumentException(
                    "Driver type is required.");
        }

        if (!Double.isFinite(maxDeliveryDistanceKm)
                || maxDeliveryDistanceKm <= 0) {

            throw new IllegalArgumentException(
                    "Maximum delivery distance must be finite and positive.");
        }

        if (maxOrderItems <= 0) {
            throw new IllegalArgumentException(
                    "Maximum order items must be greater than zero.");
        }

        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
        this.speedKmh = speedKmh;

        this.type = type;
        this.maxDeliveryDistanceKm = maxDeliveryDistanceKm;
        this.maxOrderItems = maxOrderItems;

        this.status = DriverStatus.AVAILABLE;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getSpeedKmh() {
        return speedKmh;
    }

    public DriverType getType() {
        return type;
    }

    public double getMaxDeliveryDistanceKm() {
        return maxDeliveryDistanceKm;
    }

    public int getMaxOrderItems() {
        return maxOrderItems;
    }

    public DriverStatus getStatus() {
        return status;
    }

    public boolean isAvailable() {
        return status == DriverStatus.AVAILABLE;
    }

    public boolean canDeliver(
            double deliveryDistanceKm,
            int totalItemQuantity) {

        if (!Double.isFinite(deliveryDistanceKm)
                || deliveryDistanceKm < 0) {

            throw new IllegalArgumentException(
                    "Delivery distance must be finite and nonnegative.");
        }

        if (totalItemQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Total item quantity must be greater than zero.");
        }

        return isAvailable()
                && deliveryDistanceKm <= maxDeliveryDistanceKm
                && totalItemQuantity <= maxOrderItems;
    }

    public void markBusy() {
        if (!isAvailable()) {
            throw new IllegalStateException(
                    "Driver is already busy.");
        }

        status = DriverStatus.BUSY;
    }

    public void markAvailable() {
        status = DriverStatus.AVAILABLE;
    }
}