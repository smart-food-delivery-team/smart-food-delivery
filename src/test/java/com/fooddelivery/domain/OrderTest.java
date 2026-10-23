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

        restaurant = new Restaurant("r1", "Pizza Palace", true);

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
                "Nablus - Main Street");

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
                "Nablus - Main Street");

        // 10.5 * 2 + 3.0 * 3 = 30
        assertEquals(
                0,
                new BigDecimal("30.00").compareTo(order.getTotal()));
    }

    @Test
    void decimalPricesAreCalculatedExactly() {
        MenuItem item = new MenuItem("m3", "Small Item", 0.1, true);
        restaurant.addMenuItem(item);

        Order order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(item, 3)),
                "Nablus - Main Street");

        assertEquals(
                0,
                new BigDecimal("0.30").compareTo(order.getTotal()));
    }

    @Test
    void emptyOrderIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        "o1", customer, restaurant,
                        List.of(), "Nablus - Main Street"));
    }

    @Test
    void zeroQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new OrderItem(pizza, 0));
    }

    @Test
    void negativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new OrderItem(pizza, -2));
    }

    @Test
    void unavailableItemIsRejected() {
        MenuItem unavailable = new MenuItem(
                "m4", "Unavailable Pizza", 12.0, false);

        restaurant.addMenuItem(unavailable);

        assertThrows(IllegalArgumentException.class, () ->
                new OrderItem(unavailable, 1));
    }

    @Test
    void itemFromAnotherRestaurantIsRejected() {
        MenuItem foreignItem = new MenuItem(
                "m5", "Burger", 8.0, true);

        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        "o1", customer, restaurant,
                        List.of(new OrderItem(foreignItem, 1)),
                        "Nablus - Main Street"));
    }

    @Test
    void closedRestaurantIsRejected() {
        Restaurant closed = new Restaurant("r2", "Closed Diner", false);
        closed.addMenuItem(pizza);

        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        "o1", customer, closed,
                        List.of(new OrderItem(pizza, 1)),
                        "Nablus - Main Street"));
    }

    @Test
    void blankAddressIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        "o1", customer, restaurant,
                        List.of(new OrderItem(pizza, 1)), "   "));
    }

    @Test
    void managerCannotPlaceCustomerOrder() {
        User manager = new User(
                "manager1", "manager123", UserRole.MANAGER);

        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        "o1", manager, restaurant,
                        List.of(new OrderItem(pizza, 1)),
                        "Nablus - Main Street"));
    }

    @Test
    void orderItemsCannotBeModifiedThroughGetter() {
        Order order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 1)),
                "Nablus - Main Street");

        assertThrows(UnsupportedOperationException.class, () ->
                order.getItems().clear());
    }
}