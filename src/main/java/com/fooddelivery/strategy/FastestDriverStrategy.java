package com.fooddelivery.strategy;

import java.util.List;

import com.fooddelivery.domain.Driver;

public class FastestDriverStrategy
        implements DriverSelectionStrategy {

    @Override
    public Driver selectDriver(
            List<Driver> eligibleDrivers,
            double restaurantX,
            double restaurantY) {

        if (eligibleDrivers == null || eligibleDrivers.isEmpty()) {
            throw new IllegalArgumentException(
                    "No eligible drivers are available.");
        }

        if (!Double.isFinite(restaurantX)
                || !Double.isFinite(restaurantY)) {
            throw new IllegalArgumentException(
                    "Restaurant coordinates must be finite numbers.");
        }

        Driver fastestDriver = null;
        double shortestTime = Double.POSITIVE_INFINITY;

        for (Driver driver : eligibleDrivers) {
            if (driver == null || !driver.isAvailable()) {
                continue;
            }

            double distance = Math.hypot(
                    driver.getX() - restaurantX,
                    driver.getY() - restaurantY);

            double estimatedHours = distance / driver.getSpeedKmh();

            if (fastestDriver == null || estimatedHours < shortestTime) {
                shortestTime = estimatedHours;
                fastestDriver = driver;
            }
        }

        if (fastestDriver == null) {
            throw new IllegalArgumentException(
                    "No eligible drivers are available.");
        }

        return fastestDriver;
    }
}