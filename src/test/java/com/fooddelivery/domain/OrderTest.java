package com.fooddelivery.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class OrderTest {

    private User customer;
    private Restaurant restaurant;
    private MenuItem pizza;
    private MenuItem fries;

    @BeforeEach
    void setUp() {
        customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        restaurant = new Restaurant(
                "r1", "Pizza Palace", true);

        pizza = new MenuItem("m1", "Pizza", 10.5, true);
        fries = new MenuItem("m2", "Fries", 3.0, true);

        restaurant.addMenuItem(pizza);
        restaurant.addMenuItem(fries);
    }

    @Test
    void validOrderStartsAsPending() {
        Order order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 1)),
                "Downtown",
                "Main Street, Building 12");

        assertEquals("o1", order.getId());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertSame(customer, order.getCustomer());
        assertSame(restaurant, order.getRestaurant());
    }

    @Test
    void orderTotalIncludesAllItemsAndQuantities() {
        Order order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(
                        new OrderItem(pizza, 2),
                        new OrderItem(fries, 3)),
                "Downtown",
                "Main Street, Building 12");

        // Food: 10.5 * 2 + 3.0 * 3 = 30.00
        assertEquals(
                0,
                new BigDecimal("30.00")
                        .compareTo(order.getSubtotal()));

        // Default distance: 2 km, delivery fee: 5.00
        assertEquals(
                0,
                new BigDecimal("5.00")
                        .compareTo(order.getDeliveryFee()));

        assertEquals(
                0,
                new BigDecimal("35.00")
                        .compareTo(order.getTotal()));
    }

    @Test
    void decimalPricesAreCalculatedExactly() {
        MenuItem item = new MenuItem(
                "m3", "Small Item", 0.1, true);

        restaurant.addMenuItem(item);

        Order order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(item, 3)),
                "Downtown",
                "Main Street, Building 12");

        assertEquals(
                0,
                new BigDecimal("0.30")
                        .compareTo(order.getSubtotal()));

        assertEquals(
                0,
                new BigDecimal("5.30")
                        .compareTo(order.getTotal()));
    }

    @Test
    void emptyOrderIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1",
                        customer,
                        restaurant,
                        List.of(),
                        "Downtown",
                        "Main Street, Building 12"));
    }

    @Test
    void zeroQuantityIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new OrderItem(pizza, 0));
    }

    @Test
    void negativeQuantityIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new OrderItem(pizza, -2));
    }

    @Test
    void unavailableItemIsRejected() {
        MenuItem unavailable = new MenuItem(
                "m4", "Unavailable Pizza", 12.0, false);

        restaurant.addMenuItem(unavailable);

        assertThrows(
                IllegalArgumentException.class,
                () -> new OrderItem(unavailable, 1));
    }

    @Test
    void itemFromAnotherRestaurantIsRejected() {
        MenuItem foreignItem = new MenuItem(
                "m5", "Burger", 8.0, true);

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1",
                        customer,
                        restaurant,
                        List.of(new OrderItem(foreignItem, 1)),
                        "Downtown",
                        "Main Street, Building 12"));
    }

    @Test
    void closedRestaurantIsRejected() {
        Restaurant closed = new Restaurant(
                "r2", "Closed Diner", false);

        closed.addMenuItem(pizza);

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1",
                        customer,
                        closed,
                        List.of(new OrderItem(pizza, 1)),
                        "Downtown",
                        "Main Street, Building 12"));
    }

    @Test
    void blankAddressIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1",
                        customer,
                        restaurant,
                        List.of(new OrderItem(pizza, 1)),
                        "Downtown",
                        "   "));
    }

    @Test
    void managerCannotPlaceCustomerOrder() {
        User manager = new User(
                "manager1", "manager123", UserRole.MANAGER);

        assertThrows(
                IllegalArgumentException.class,
                () -> new Order(
                        "o1",
                        manager,
                        restaurant,
                        List.of(new OrderItem(pizza, 1)),
                        "Downtown",
                        "Main Street, Building 12"));
    }

    @Test
    void orderItemsCannotBeModifiedThroughGetter() {
        Order order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 1)),
                "Downtown",
                "Main Street, Building 12");

        assertThrows(
                UnsupportedOperationException.class,
                () -> order.getItems().clear());
    }
}