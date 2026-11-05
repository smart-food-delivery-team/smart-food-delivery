package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.PaymentStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;

public class OrderStatusServiceTest {

    private OrderRepository orderRepository;
    private OrderService orderService;
    private CashPaymentService paymentService;
    private Order order;

    @BeforeEach
    void setUp() {
        orderRepository = new OrderRepository();

        RestaurantRepository restaurantRepository =
                new RestaurantRepository();

        Restaurant restaurant = new Restaurant(
                "r1", "Pizza Palace", true);

        MenuItem pizza = new MenuItem(
                "m1", "Pizza", 10.5, true);

        restaurant.addMenuItem(pizza);
        restaurantRepository.add(restaurant);

        User customer = new User(
                "customer1",
                "customer123",
                UserRole.CUSTOMER);

        orderService = new OrderService(
                orderRepository,
                restaurantRepository,
                new NotificationManager());

        paymentService = new CashPaymentService(orderRepository);

        order = orderService.placeOrder(
                customer,
                "r1",
                List.of(new OrderItem(pizza, 2)),
                "Downtown",
                "Main Street, Building 12");
    }

    private void moveToReady() {
        orderService.updateOrderStatus(
                order, OrderStatus.CONFIRMED);

        orderService.updateOrderStatus(
                order, OrderStatus.PREPARING);

        orderService.updateOrderStatus(
                order, OrderStatus.READY);
    }

    private Driver moveToOutForDelivery() {
        moveToReady();

        Driver driver = new Driver(
                "d1", "Ahmad", 2, 0, 30);

        order.assignDriver(driver);

        orderService.updateOrderStatus(
                order, OrderStatus.OUT_FOR_DELIVERY);

        return driver;
    }

    private void payOrder() {
        paymentService.pay(
                order.getId(), order.getTotal());
    }

    @Test
    void validStatusChangesAreSaved() {
        moveToReady();

        assertEquals(
                OrderStatus.READY,
                orderRepository.findById(order.getId())
                        .orElseThrow()
                        .getStatus());
    }

    @Test
    void skippingPreparationIsRejected() {
        orderService.confirmOrder(order);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(
                        order, OrderStatus.READY));

        assertEquals(
                OrderStatus.CONFIRMED,
                order.getStatus());
    }

    @Test
    void deliveryWithoutDriverIsRejected() {
        moveToReady();

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(
                        order, OrderStatus.OUT_FOR_DELIVERY));

        assertEquals(
                "Assign a driver before sending the order for delivery.",
                error.getMessage());

        assertEquals(OrderStatus.READY, order.getStatus());
        assertNull(order.getAssignedDriver());
    }

    @Test
    void deliveryWithAssignedDriverIsAccepted() {
        Driver driver = moveToOutForDelivery();

        assertEquals(
                OrderStatus.OUT_FOR_DELIVERY,
                order.getStatus());

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertFalse(driver.isAvailable());
    }

    @Test
    void completingDeliveryWithoutPaymentIsRejected() {
        Driver driver = moveToOutForDelivery();

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(
                        order, OrderStatus.DELIVERED));

        assertEquals(
                OrderStatus.OUT_FOR_DELIVERY,
                order.getStatus());

        assertEquals(
                OrderStatus.OUT_FOR_DELIVERY,
                orderRepository.findById(order.getId())
                        .orElseThrow()
                        .getStatus());

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertFalse(driver.isAvailable());
        assertNull(order.getPayment());
    }

    @Test
    void completingPaidDeliveryReleasesDriver() {
        Driver driver = moveToOutForDelivery();

        payOrder();

        orderService.updateOrderStatus(
                order, OrderStatus.DELIVERED);

        assertEquals(
                OrderStatus.DELIVERED,
                orderRepository.findById(order.getId())
                        .orElseThrow()
                        .getStatus());

        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());

        assertTrue(driver.isAvailable());
        assertSame(driver, order.getAssignedDriver());
    }

    @Test
    void deliveredOrderCannotBeChanged() {
        Driver driver = moveToOutForDelivery();

        payOrder();

        orderService.updateOrderStatus(
                order, OrderStatus.DELIVERED);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(
                        order, OrderStatus.PENDING));

        assertEquals(
                OrderStatus.DELIVERED,
                order.getStatus());

        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());

        assertTrue(driver.isAvailable());
    }

    @Test
    void nullStatusIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.updateOrderStatus(
                        order, null));

        assertEquals(
                OrderStatus.PENDING,
                order.getStatus());
    }

    @Test
    void nullOrderIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.updateOrderStatus(
                        null, OrderStatus.CONFIRMED));
    }
}