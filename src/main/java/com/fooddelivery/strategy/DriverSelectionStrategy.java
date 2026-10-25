package com.fooddelivery.strategy;

import java.util.List;

import com.fooddelivery.domain.Driver;

public interface DriverSelectionStrategy {

    Driver selectDriver(
            List<Driver> eligibleDrivers,
            double restaurantX,
            double restaurantY);
}