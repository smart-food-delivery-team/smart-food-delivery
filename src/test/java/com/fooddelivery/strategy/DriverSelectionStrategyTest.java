package com.fooddelivery.strategy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.Driver;

public class DriverSelectionStrategyTest {

    private DriverSelectionStrategy nearestStrategy;
    private DriverSelectionStrategy fastestStrategy;

    private Driver nearDriver;
    private Driver fastDriver;

    @BeforeEach
    void setUp() {
        nearestStrategy = new NearestDriverStrategy();
        fastestStrategy = new FastestDriverStrategy();

        // Restaurant location in these tests: (0, 0).
        // Near driver: 2 km away, arrival time = 12 minutes.
        nearDriver = new Driver(
                "d1", "Near Driver", 2, 0, 10);

        // Fast driver: 4 km away, arrival time = 6 minutes.
        fastDriver = new Driver(
                "d2", "Fast Driver", 4, 0, 40);
    }

    @Test
    void nearestStrategySelectsClosestDriver() {
        Driver selected = nearestStrategy.selectDriver(
                List.of(fastDriver, nearDriver), 0, 0);

        assertSame(nearDriver, selected);
    }

    @Test
    void fastestStrategySelectsShortestArrivalTime() {
        Driver selected = fastestStrategy.selectDriver(
                List.of(nearDriver, fastDriver), 0, 0);

        assertSame(fastDriver, selected);
    }

    @Test
    void nearestStrategyUsesBothCoordinates() {
        Driver diagonalDriver = new Driver(
                "d3", "Diagonal Driver", 3, 4, 30);

        Driver otherDriver = new Driver(
                "d4", "Other Driver", 0, 6, 30);

        Driver selected = nearestStrategy.selectDriver(
                List.of(otherDriver, diagonalDriver), 0, 0);

        assertSame(diagonalDriver, selected);
    }

    @Test
    void nearestStrategyUsesRestaurantLocation() {
        Driver selected = nearestStrategy.selectDriver(
                List.of(nearDriver, fastDriver), 5, 0);

        assertSame(fastDriver, selected);
    }

    @Test
    void nearestStrategyIgnoresBusyDriver() {
        nearDriver.markBusy();

        Driver selected = nearestStrategy.selectDriver(
                List.of(nearDriver, fastDriver), 0, 0);

        assertSame(fastDriver, selected);
    }

    @Test
    void fastestStrategyIgnoresBusyDriver() {
        fastDriver.markBusy();

        Driver selected = fastestStrategy.selectDriver(
                List.of(nearDriver, fastDriver), 0, 0);

        assertSame(nearDriver, selected);
    }

    @Test
    void nearestStrategyRejectsEmptyList() {
        assertThrows(
                IllegalArgumentException.class,
                () -> nearestStrategy.selectDriver(
                        List.of(), 0, 0));
    }

    @Test
    void fastestStrategyRejectsEmptyList() {
        assertThrows(
                IllegalArgumentException.class,
                () -> fastestStrategy.selectDriver(
                        List.of(), 0, 0));
    }

    @Test
    void bothStrategiesRejectListOfBusyDrivers() {
        nearDriver.markBusy();
        fastDriver.markBusy();

        List<Driver> drivers = List.of(nearDriver, fastDriver);

        assertThrows(
                IllegalArgumentException.class,
                () -> nearestStrategy.selectDriver(drivers, 0, 0));

        assertThrows(
                IllegalArgumentException.class,
                () -> fastestStrategy.selectDriver(drivers, 0, 0));
    }

    @Test
    void selectingDriverDoesNotMarkThemBusy() {
        nearestStrategy.selectDriver(
                List.of(nearDriver, fastDriver), 0, 0);

        fastestStrategy.selectDriver(
                List.of(nearDriver, fastDriver), 0, 0);

        assertTrue(nearDriver.isAvailable());
        assertTrue(fastDriver.isAvailable());
    }
}