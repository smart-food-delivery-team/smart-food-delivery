package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;

public class OrderServiceTest {

    private OrderRepository orderRepository;
    private OrderService orderService;

    private User customer;
    private MenuItem pizza;

    @BeforeEach
    void setUp() {
        orderRepository = new OrderRepository();

        RestaurantRepository restaurantRepository =
                new RestaurantRepository();

        Restaurant restaurant =
                new Restaurant("r1", "Pizza Palace", true);

        pizza = new MenuItem("m1", "Pizza", 10.5, true);
        restaurant.addMenuItem(pizza);

        restaurantRepository.add(restaurant);

        customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        orderService = new OrderService(
                orderRepository, restaurantRepository);
    }

    @Test
    void validOrderIsSavedWithCorrectTotalAndStatus() {
        Order order = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 2)),
                "Nablus - Main Street");

        assertFalse(order.getId().isBlank());
        assertEquals(OrderStatus.PENDING, order.getStatus());

        assertEquals(
                0,
                new BigDecimal("21.00").compareTo(order.getTotal()));

        assertSame(
                order,
                orderRepository.findById(order.getId()).orElseThrow());

        assertEquals(1, orderRepository.findAll().size());
    }

    @Test
    void emptyOrderIsRejectedWithoutSaving() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(),
                        "Nablus - Main Street"));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void unknownRestaurantIsRejectedWithoutSaving() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.placeOrder(
                        customer,
                        "unknown",
                        List.of(new OrderItem(pizza, 1)),
                        "Nablus - Main Street"));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void blankAddressIsRejectedWithoutSaving() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.placeOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 1)),
                        "   "));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void customerOnlyGetsTheirOwnOrders() {
        User otherCustomer = new User(
                "customer2", "password123", UserRole.CUSTOMER);

        Order firstOrder = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 1)),
                "Nablus - Main Street");

        orderService.placeOrder(
                otherCustomer,
                "r1",
                List.of(new OrderItem(pizza, 2)),
                "Nablus - Second Street");

        List<Order> result = orderService.getCustomerOrders(customer);

        assertEquals(1, result.size());
        assertSame(firstOrder, result.get(0));
    }

    @Test
    void customerWithNoOrdersGetsEmptyList() {
        assertTrue(orderService.getCustomerOrders(customer).isEmpty());
    }

    @Test
    void managerCannotPlaceOrder() {
        User manager = new User(
                "manager1", "manager123", UserRole.MANAGER);

        assertThrows(IllegalArgumentException.class, () ->
                orderService.placeOrder(
                        manager,
                        "r1",
                        List.of(new OrderItem(pizza, 1)),
                        "Nablus - Main Street"));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void multipleOrdersAreSavedWithDifferentIds() {
        Order first = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 1)),
                "Nablus - Main Street");

        Order second = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 2)),
                "Nablus - Main Street");

        assertNotEquals(first.getId(), second.getId());
        assertEquals(2, orderRepository.findAll().size());
    }
}