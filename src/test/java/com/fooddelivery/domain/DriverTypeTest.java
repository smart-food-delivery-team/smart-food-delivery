package com.fooddelivery.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class DriverTypeTest {

    @Test
    void bicycleAcceptsDistanceAndCapacityAtTheirLimits() {
        Driver driver = new BicycleDriver(
                "b1", "Ahmad", 0, 0, 15, 5, 6);

        assertEquals(DriverType.BICYCLE, driver.getType());
        assertTrue(driver.canDeliver(5, 6));
    }

    @Test
    void bicycleRejectsDistanceAboveLimit() {
        Driver driver = new BicycleDriver(
                "b1", "Ahmad", 0, 0, 15, 5, 6);

        assertFalse(driver.canDeliver(5.01, 1));
    }

    @Test
    void bicycleRejectsQuantityAboveCapacity() {
        Driver driver = new BicycleDriver(
                "b1", "Ahmad", 0, 0, 15, 5, 6);

        assertFalse(driver.canDeliver(2, 7));
    }

    @Test
    void motorcycleSupportsMediumDistance() {
        Driver driver = new MotorcycleDriver(
                "m1", "Omar", 0, 0, 40, 15, 12);

        assertEquals(DriverType.MOTORCYCLE, driver.getType());
        assertTrue(driver.canDeliver(15, 12));
        assertFalse(driver.canDeliver(15.01, 1));
    }

    @Test
    void motorcycleRejectsQuantityAboveCapacity() {
        Driver driver = new MotorcycleDriver(
                "m1", "Omar", 0, 0, 40, 15, 12);

        assertFalse(driver.canDeliver(5, 13));
    }

    @Test
    void carSupportsLargerOrders() {
        Driver driver = new CarDriver(
                "c1", "Ali", 0, 0, 50, 50, 40);

        assertEquals(DriverType.CAR, driver.getType());
        assertTrue(driver.canDeliver(20, 40));
        assertFalse(driver.canDeliver(20, 41));
    }

    @Test
    void carRejectsDistanceAboveLimit() {
        Driver driver = new CarDriver(
                "c1", "Ali", 0, 0, 50, 50, 40);

        assertFalse(driver.canDeliver(50.01, 1));
    }

    @Test
    void electricVehicleAcceptsTripAtRemainingRangeLimit() {
        Driver driver = new ElectricVehicleDriver(
                "e1", "Sami", 0, 0, 50, 50, 30, 8);

        assertEquals(
                DriverType.ELECTRIC_VEHICLE,
                driver.getType());

        assertTrue(driver.canDeliver(8, 10));
    }

    @Test
    void electricVehicleRejectsInsufficientRange() {
        Driver driver = new ElectricVehicleDriver(
                "e1", "Sami", 0, 0, 50, 50, 30, 8);

        assertFalse(driver.canDeliver(8.01, 10));
    }

    @Test
    void electricVehicleStillRespectsMaximumDeliveryDistance() {
        Driver driver = new ElectricVehicleDriver(
                "e1", "Sami", 0, 0, 50, 10, 30, 100);

        assertFalse(driver.canDeliver(11, 1));
    }

    @Test
    void electricVehicleStillRespectsCapacity() {
        Driver driver = new ElectricVehicleDriver(
                "e1", "Sami", 0, 0, 50, 50, 30, 100);

        assertFalse(driver.canDeliver(5, 31));
    }

    @Test
    void busyDriversOfEveryTypeAreIneligible() {
        Driver[] drivers = {
                new BicycleDriver(
                        "b1", "Ahmad", 0, 0, 15, 5, 6),

                new MotorcycleDriver(
                        "m1", "Omar", 0, 0, 40, 15, 12),

                new CarDriver(
                        "c1", "Ali", 0, 0, 50, 50, 40),

                new ElectricVehicleDriver(
                        "e1", "Sami", 0, 0, 50, 50, 30, 100)
        };

        for (Driver driver : drivers) {
            driver.markBusy();

            assertFalse(
                    driver.canDeliver(2, 1),
                    "Busy driver must be ineligible: "
                            + driver.getType());
        }
    }

    @Test
    void negativeDeliveryDistanceIsRejected() {
        Driver driver = new BicycleDriver(
                "b1", "Ahmad", 0, 0, 15, 5, 6);

        assertThrows(
                IllegalArgumentException.class,
                () -> driver.canDeliver(-1, 1));
    }

    @Test
    void zeroQuantityIsRejected() {
        Driver driver = new CarDriver(
                "c1", "Ali", 0, 0, 50, 50, 40);

        assertThrows(
                IllegalArgumentException.class,
                () -> driver.canDeliver(2, 0));
    }

    @Test
    void invalidBatteryRangeIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ElectricVehicleDriver(
                        "e1", "Sami",
                        0, 0, 50, 50, 30, -1));

        assertThrows(
                IllegalArgumentException.class,
                () -> new ElectricVehicleDriver(
                        "e2", "Sami",
                        0, 0, 50, 50, 30, Double.NaN));
    }
}