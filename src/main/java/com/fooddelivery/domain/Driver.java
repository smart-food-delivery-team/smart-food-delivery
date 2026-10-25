package com.fooddelivery.domain;

public class Driver {

    private final String id;
    private final String name;
    private final double x;
    private final double y;
    private final double speedKmh;

    private DriverStatus status;

    public Driver(
            String id,
            String name,
            double x,
            double y,
            double speedKmh) {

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

        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
        this.speedKmh = speedKmh;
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

    public DriverStatus getStatus() {
        return status;
    }

    public boolean isAvailable() {
        return status == DriverStatus.AVAILABLE;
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