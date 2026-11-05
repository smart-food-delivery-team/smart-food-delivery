package com.fooddelivery.persistence;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import com.fooddelivery.domain.BicycleDriver;
import com.fooddelivery.domain.CarDriver;
import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.DriverStatus;
import com.fooddelivery.domain.DriverType;
import com.fooddelivery.domain.ElectricVehicleDriver;
import com.fooddelivery.domain.MotorcycleDriver;

public class DriverRepository {

    private final Map<String, Driver> drivers =
            new LinkedHashMap<>();

    private final TextFileStorage storage;

    public DriverRepository() {
        storage = null;
    }

    public DriverRepository(Path filePath) {
        storage = new TextFileStorage(filePath);
        load();
    }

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

        try {
            save();
        } catch (RuntimeException error) {
            drivers.remove(driver.getId());
            throw error;
        }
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

    public void save() {
        if (storage == null) {
            return;
        }

        Properties data = new Properties();

        data.setProperty("format.version", "1");
        data.setProperty(
                "driver.count",
                Integer.toString(drivers.size()));

        int index = 0;

        for (Driver driver : drivers.values()) {
            String prefix = "driver." + index + ".";

            data.setProperty(prefix + "id", driver.getId());
            data.setProperty(prefix + "name", driver.getName());

            data.setProperty(
                    prefix + "type",
                    driver.getType().name());

            data.setProperty(
                    prefix + "x",
                    Double.toString(driver.getX()));

            data.setProperty(
                    prefix + "y",
                    Double.toString(driver.getY()));

            data.setProperty(
                    prefix + "speed",
                    Double.toString(driver.getSpeedKmh()));

            data.setProperty(
                    prefix + "maxDistance",
                    Double.toString(
                            driver.getMaxDeliveryDistanceKm()));

            data.setProperty(
                    prefix + "maxItems",
                    Integer.toString(driver.getMaxOrderItems()));

            data.setProperty(
                    prefix + "status",
                    driver.getStatus().name());

            if (driver instanceof ElectricVehicleDriver electric) {
                data.setProperty(
                        prefix + "remainingRange",
                        Double.toString(
                                electric.getRemainingRangeKm()));
            }

            index++;
        }

        try {
            StringWriter writer = new StringWriter();
            data.store(writer, "Smart Food Delivery - Drivers");

            storage.writeLines(
                    writer.toString().lines().toList());

        } catch (IOException error) {
            throw new UncheckedIOException(
                    "Could not prepare driver data.",
                    error);
        }
    }

    private void load() {
        List<String> lines = storage.readLines();

        if (lines.isEmpty()) {
            return;
        }

        Properties data = new Properties();

        try {
            data.load(new StringReader(
                    String.join("\n", lines)));

            if (!"1".equals(required(data, "format.version"))) {
                throw new IllegalArgumentException(
                        "Unsupported driver file version.");
            }

            int count = Integer.parseInt(
                    required(data, "driver.count"));

            if (count < 0) {
                throw new IllegalArgumentException(
                        "Driver count must not be negative.");
            }

            Map<String, Driver> loadedDrivers =
                    new LinkedHashMap<>();

            for (int index = 0; index < count; index++) {
                String prefix = "driver." + index + ".";

                Driver driver = readDriver(data, prefix);

                DriverStatus status = DriverStatus.valueOf(
                        required(data, prefix + "status"));

                if (status == DriverStatus.BUSY) {
                    driver.markBusy();
                }

                if (loadedDrivers.putIfAbsent(
                        driver.getId(), driver) != null) {

                    throw new IllegalArgumentException(
                            "Duplicate driver ID in file.");
                }
            }

            drivers.putAll(loadedDrivers);

        } catch (IOException | IllegalArgumentException error) {
            throw new IllegalStateException(
                    "Could not load drivers. Check the driver data file.",
                    error);
        }
    }

    private Driver readDriver(
            Properties data,
            String prefix) {

        String id = required(data, prefix + "id");
        String name = required(data, prefix + "name");

        DriverType type = DriverType.valueOf(
                required(data, prefix + "type"));

        double x = Double.parseDouble(
                required(data, prefix + "x"));

        double y = Double.parseDouble(
                required(data, prefix + "y"));

        double speed = Double.parseDouble(
                required(data, prefix + "speed"));

        double maxDistance = Double.parseDouble(
                required(data, prefix + "maxDistance"));

        int maxItems = Integer.parseInt(
                required(data, prefix + "maxItems"));

        switch (type) {
            case BICYCLE:
                return new BicycleDriver(
                        id, name, x, y,
                        speed, maxDistance, maxItems);

            case MOTORCYCLE:
                return new MotorcycleDriver(
                        id, name, x, y,
                        speed, maxDistance, maxItems);

            case CAR:
                return new CarDriver(
                        id, name, x, y,
                        speed, maxDistance, maxItems);

            case ELECTRIC_VEHICLE:
                double remainingRange = Double.parseDouble(
                        required(data, prefix + "remainingRange"));

                return new ElectricVehicleDriver(
                        id, name, x, y,
                        speed, maxDistance, maxItems,
                        remainingRange);

            default:
                throw new IllegalArgumentException(
                        "Unsupported driver type.");
        }
    }

    private String required(
            Properties data,
            String key) {

        String value = data.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing driver property: " + key);
        }

        return value;
    }
}