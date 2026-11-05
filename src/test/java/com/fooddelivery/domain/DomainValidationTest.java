package com.fooddelivery.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fooddelivery.strategy.*;

public class DomainValidationTest {

    private final User customer = new User(
            "customer1", "customer123", UserRole.CUSTOMER);

    private final Restaurant restaurant =
            new Restaurant("r1", "Pizza", true);

    private final MenuItem item =
            new MenuItem("m1", "Pizza", 10, true);

    public DomainValidationTest() {
        restaurant.addMenuItem(item);
    }

    private Order create(
            double distance,
            DeliveryFeeStrategy delivery,
            PricingStrategy pricing) {

        return new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(item, 3)),
                "Downtown",
                "Main Street",
                distance,
                delivery,
                pricing);
    }

    @Test
    void invalidOrderDistanceAndMissingStrategiesAreRejected() {
        DeliveryFeeStrategy delivery =
                distance -> BigDecimal.ONE;

        PricingStrategy pricing =
                (subtotal, fee) -> subtotal.add(fee);

        for (double distance : new double[] {
                -1,
                Double.NaN,
                Double.POSITIVE_INFINITY
        }) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> create(distance, delivery, pricing));
        }

        assertThrows(
                IllegalArgumentException.class,
                () -> create(2, null, pricing));

        assertThrows(
                IllegalArgumentException.class,
                () -> create(2, delivery, null));
    }

    @Test
    void invalidStrategyResultsAreRejected() {
        for (BigDecimal amount : new BigDecimal[] {
                null,
                BigDecimal.ONE.negate()
        }) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> create(
                            2,
                            distance -> amount,
                            (subtotal, fee) -> subtotal));

            assertThrows(
                    IllegalArgumentException.class,
                    () -> create(
                            2,
                            distance -> BigDecimal.ONE,
                            (subtotal, fee) -> amount));
        }
    }

    @Test
    void invalidOrderIdentityCustomerRestaurantAndZoneAreRejected() {
        List<OrderItem> items =
                List.of(new OrderItem(item, 2));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        null, customer, restaurant,
                        items, "Downtown"));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1", null, restaurant,
                        items, "Downtown"));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1", customer, null,
                        items, "Downtown"));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1", customer, restaurant,
                        items, "", "Main Street"));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1", customer, restaurant,
                        null, "Downtown"));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1",
                        customer,
                        restaurant,
                        Arrays.asList((OrderItem) null),
                        "Downtown"));
    }

    @Test
    void excessiveCombinedQuantityIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1",
                        customer,
                        restaurant,
                        List.of(
                                new OrderItem(item, Integer.MAX_VALUE),
                                new OrderItem(item, 1)),
                        "Downtown"));
    }

    @Test
    void invalidDriverIdentityCoordinatesSpeedAndLimitsAreRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Driver(null, "Ahmad", 0, 0, 30));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Driver("d1", " ", 0, 0, 30));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Driver(
                        "d1", "Ahmad", Double.NaN, 0, 30));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Driver(
                        "d1", "Ahmad", 0, Double.NaN, 30));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Driver("d1", "Ahmad", 0, 0, 0));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Driver(
                        "d1", "Ahmad", 0, 0,
                        Double.POSITIVE_INFINITY));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Driver(
                        "d1", "Ahmad", 0, 0,
                        30, null, 5, 5));

        assertThrows(
                IllegalArgumentException.class,
                () -> new BicycleDriver(
                        "d1", "Ahmad", 0, 0,
                        10, Double.NaN, 5));

        assertThrows(
                IllegalArgumentException.class,
                () -> new BicycleDriver(
                        "d1", "Ahmad", 0, 0,
                        10, 0, 5));

        assertThrows(
                IllegalArgumentException.class,
                () -> new BicycleDriver(
                        "d1", "Ahmad", 0, 0,
                        10, 5, 0));
    }

    @Test
    void driverCannotBecomeBusyTwiceOrAcceptNonFiniteDistance() {
        Driver driver =
                new Driver("d1", "Ahmad", 0, 0, 30);

        assertThrows(
                IllegalArgumentException.class,
                () -> driver.canDeliver(Double.NaN, 2));

        driver.markBusy();

        assertThrows(
                IllegalStateException.class,
                driver::markBusy);
    }

    @Test
    void invalidUserAndStoredCredentialsAreRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new User(
                        " ", "password", UserRole.CUSTOMER));

        assertThrows(
                IllegalArgumentException.class,
                () -> new User(
                        "user", " ", UserRole.CUSTOMER));

        assertThrows(
                IllegalArgumentException.class,
                () -> new User(
                        "user", "password", null));

        assertThrows(
                IllegalArgumentException.class,
                () -> User.fromStoredCredentials(
                        "user",
                        UserRole.CUSTOMER,
                        null,
                        "hash"));

        assertThrows(
                IllegalArgumentException.class,
                () -> User.fromStoredCredentials(
                        "user",
                        UserRole.CUSTOMER,
                        "AA==",
                        "AA=="));

        assertFalse(customer.matchesPassword(null));
        assertFalse(customer.matchesPassword(" "));
    }

    @Test
    void invalidRestaurantAndMenuValuesAreRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Restaurant("", "Pizza", true));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Restaurant("r2", " ", true));

        assertThrows(
                IllegalArgumentException.class,
                () -> new Restaurant(
                        "r2", "Pizza", true, Double.NaN, 0));

        assertThrows(
                IllegalArgumentException.class,
                () -> restaurant.addMenuItem(null));

        assertThrows(
                IllegalArgumentException.class,
                () -> new MenuItem("m2", " ", 2, true));

        assertThrows(
                IllegalArgumentException.class,
                () -> new MenuItem("m2", "Pizza", 0, true));

        assertThrows(
                IllegalArgumentException.class,
                () -> new OrderItem(null, 1));

        assertThrows(
                IllegalArgumentException.class,
                () -> new OrderItem(
                        new MenuItem(
                                "m2", "Pizza", Double.NaN, true),
                        1));

        assertFalse(restaurant.isZoneAllowed(null));
    }

    @Test
    void missingOrMismatchedPaymentIsRejected() {
        Order order = create(
                2,
                distance -> BigDecimal.ONE,
                (subtotal, fee) -> subtotal.add(fee));

        assertThrows(
                IllegalArgumentException.class,
                () -> order.recordPayment(null));

        assertThrows(
                IllegalArgumentException.class,
                () -> order.recordPayment(
                        new Payment(
                                "p1",
                                "other",
                                order.getTotal(),
                                order.getTotal())));

        assertThrows(
                IllegalArgumentException.class,
                () -> order.recordPayment(
                        new Payment(
                                "p1",
                                "o1",
                                BigDecimal.ONE,
                                BigDecimal.ONE)));

        assertNull(order.getPayment());
    }

    @Test
    void driverAssignmentChecksEligibilityAndPreviousAssignment() {
        Order order = create(
                2,
                distance -> BigDecimal.ONE,
                (subtotal, fee) -> subtotal.add(fee));

        assertThrows(
                IllegalArgumentException.class,
                () -> order.assignDriver(null));

        assertThrows(
                IllegalStateException.class,
                () -> order.assignDriver(
                        new BicycleDriver(
                                "d1", "Ahmad",
                                0, 0, 10, 1, 2)));

        Driver driver =
                new Driver("d2", "Omar", 0, 0, 30);

        order.assignDriver(driver);

        assertThrows(
                IllegalStateException.class,
                () -> order.assignDriver(
                        new Driver(
                                "d3", "Ali", 0, 0, 30)));

        assertSame(driver, order.getAssignedDriver());
    }
}