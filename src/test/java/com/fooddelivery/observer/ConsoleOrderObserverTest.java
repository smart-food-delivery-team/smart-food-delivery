package com.fooddelivery.observer;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.*;

public class ConsoleOrderObserverTest {

    private Order order;
    private Driver driver;
    private ConsoleOrderObserver observer;

    @BeforeEach
    void setUp() {
        User customer = new User(
                "customer1",
                "password",
                UserRole.CUSTOMER);

        Restaurant restaurant =
                new Restaurant("r1", "Pizza Palace", true);

        MenuItem pizza =
                new MenuItem("m1", "Pizza", 10, true);

        restaurant.addMenuItem(pizza);

        order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 2)),
                "Downtown");

        driver = new Driver(
                "d1", "Ahmad", 0, 0, 30);

        observer = new ConsoleOrderObserver();
    }

    private String captureOutput(Runnable action) {
        ByteArrayOutputStream captured =
                new ByteArrayOutputStream();

        PrintStream original = System.out;

        try (PrintStream output = new PrintStream(
                captured,
                true,
                StandardCharsets.UTF_8)) {

            System.setOut(output);
            action.run();

        } finally {
            System.setOut(original);
        }

        return captured.toString(StandardCharsets.UTF_8);
    }

    @Test
    void statusWithoutDriverNotifiesCustomerAndRestaurantOnly() {
        order.setStatus(OrderStatus.CONFIRMED);

        String output = captureOutput(
                () -> observer.onOrderStatusChanged(
                        order,
                        OrderStatus.CONFIRMED));

        assertTrue(output.contains(
                "[Customer Notification] To: customer1"));

        assertTrue(output.contains(
                "[Restaurant Notification] To: Pizza Palace"));

        assertFalse(output.contains(
                "[Driver Notification]"));

        assertEquals(
                2,
                output.lines().count());

        assertTrue(output.lines().allMatch(
                line -> line.contains("Order: o1")
                        && line.contains("Status: CONFIRMED")));
    }

    @Test
    void statusWithAssignedDriverNotifiesAllThreeParties() {
        order.assignDriver(driver);
        order.setStatus(OrderStatus.CONFIRMED);

        String output = captureOutput(
                () -> observer.onOrderStatusChanged(
                        order,
                        OrderStatus.CONFIRMED));

        assertTrue(output.contains(
                "[Customer Notification] To: customer1"));

        assertTrue(output.contains(
                "[Restaurant Notification] To: Pizza Palace"));

        assertTrue(output.contains(
                "[Driver Notification] To: Ahmad"));

        assertEquals(
                3,
                output.lines().count());

        assertTrue(output.lines().allMatch(
                line -> line.contains("Order: o1")
                        && line.contains("Status: CONFIRMED")));
    }

    @Test
    void driverAssignmentNotifiesAllThreeParties() {
        order.assignDriver(driver);

        String output = captureOutput(
                () -> observer.onDriverAssigned(
                        order,
                        driver));

        assertTrue(output.contains(
                "[Customer Notification] To: customer1"));

        assertTrue(output.contains(
                "[Restaurant Notification] To: Pizza Palace"));

        assertTrue(output.contains(
                "[Driver Notification] To: Ahmad"));

        assertEquals(
                3,
                output.lines().count());

        assertTrue(output.lines().allMatch(
                line -> line.contains("Order: o1")
                        && line.contains("Assigned driver: Ahmad")));
    }
}