package com.fooddelivery.persistence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fooddelivery.domain.Driver;

public class DriverRepository {

    private final Map<String, Driver> drivers = new LinkedHashMap<>();

    public void add(Driver driver) {
        if (driver == null) {
            throw new IllegalArgumentException(
                    "Driver is required.");
        }

        if (drivers.containsKey(driver.getId())) {
            throw new IllegalArgumentException(
                    "Driver ID already exists.");
        }

        drivers.put(driver.getId(), driver);
    }

    public Optional<Driver> findById(String id) {
        return Optional.ofNullable(drivers.get(id));
    }

    public List<Driver> findAll() {
        return new ArrayList<>(drivers.values());
    }

    public List<Driver> findAvailable() {
        List<Driver> availableDrivers = new ArrayList<>();

        for (Driver driver : drivers.values()) {
            if (driver.isAvailable()) {
                availableDrivers.add(driver);
            }
        }

        return availableDrivers;
    }
}