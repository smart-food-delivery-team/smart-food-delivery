package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.ExpressOrder;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderType;
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.PaymentStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.domain.StandardOrder;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;

public class OrderTypeServiceTest {

    private OrderRepository orderRepository;
    private OrderService orderService;

    private User customer;
    private MenuItem pizza;
    private List<OrderItem> items;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        orderRepository = new OrderRepository();

        RestaurantRepository restaurantRepository =
                new RestaurantRepository();

        Restaurant restaurant = new Restaurant(
                "r1", "Pizza Palace", true);

        pizza = new MenuItem("m1", "Pizza", 10.5, true);
        restaurant.addMenuItem(pizza);

        restaurantRepository.add(restaurant);

        customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        items = List.of(new OrderItem(pizza, 2));

        Clock clock = Clock.fixed(
                Instant.parse("2026-11-05T10:00:00Z"),
                ZoneOffset.UTC);

        now = LocalDateTime.now(clock);

        orderService = new OrderService(
                orderRepository,
                restaurantRepository,
                new NotificationManager(),
                clock);
    }

    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual));
    }

    @Test
    void standardOrderIsCreatedAndSaved() {
        Order order = orderService.placeOrder(
                customer,
                "r1",
                items,
                "Downtown",
                "Main Street, Building 12");

        assertInstanceOf(StandardOrder.class, order);
        assertEquals(OrderType.STANDARD, order.getOrderType());

        assertAmount("21.00", order.getSubtotal());
        assertAmount("5.00", order.getDeliveryFee());
        assertAmount("26.00", order.getTotal());

        assertSame(
                order,
                orderRepository.findById(order.getId()).orElseThrow());
    }

    @Test
    void expressOrderIsSavedWithOneExpressFee() {
        Order order = orderService.placeExpressOrder(
                customer,
                "r1",
                items,
                "Downtown",
                "Main Street, Building 12",
                new BigDecimal("3.00"));

        ExpressOrder express = assertInstanceOf(
                ExpressOrder.class, order);

        assertEquals(OrderType.EXPRESS, order.getOrderType());

        assertAmount("3.00", express.getExpressFee());
        assertAmount("29.00", order.getTotal());

        assertSame(
                order,
                orderRepository.findById(order.getId()).orElseThrow());
    }

    @Test
    void futureScheduledOrderIsSavedWithItsTime() {
        LocalDateTime deliveryTime = now.plusHours(2);

        Order order = orderService.placeScheduledOrder(
                customer,
                "r1",
                items,
                "Downtown",
                "Main Street, Building 12",
                deliveryTime);

        ScheduledOrder scheduled = assertInstanceOf(
                ScheduledOrder.class, order);

        assertEquals(OrderType.SCHEDULED, order.getOrderType());

        assertEquals(
                deliveryTime,
                scheduled.getScheduledDeliveryTime());

        assertAmount("26.00", order.getTotal());

        assertSame(
                order,
                orderRepository.findById(order.getId()).orElseThrow());
    }

    @Test
    void pastScheduledTimeIsRejectedWithoutSaving() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeScheduledOrder(
                        customer,
                        "r1",
                        items,
                        "Downtown",
                        "Main Street, Building 12",
                        now.minusMinutes(1)));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void scheduledTimeEqualToNowIsRejectedWithoutSaving() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeScheduledOrder(
                        customer,
                        "r1",
                        items,
                        "Downtown",
                        "Main Street, Building 12",
                        now));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void invalidExpressFeeIsRejectedWithoutSaving() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeExpressOrder(
                        customer,
                        "r1",
                        items,
                        "Downtown",
                        "Main Street, Building 12",
                        new BigDecimal("-3.00")));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void expressOrderStillRequiresMinimumFoodSubtotal() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeExpressOrder(
                        customer,
                        "r1",
                        List.of(new OrderItem(pizza, 1)),
                        "Downtown",
                        "Main Street, Building 12",
                        new BigDecimal("3.00")));

        assertTrue(
                error.getMessage().contains("minimum order amount"));

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void scheduledOrderOutsideDeliveryZoneIsRejected() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeScheduledOrder(
                        customer,
                        "r1",
                        items,
                        "Outside City",
                        "Main Street, Building 12",
                        now.plusHours(2)));

        assertEquals(
                "Delivery address is out of the restaurant's allowed zones.",
                error.getMessage());

        assertTrue(orderRepository.findAll().isEmpty());
    }

    @Test
    void cashPaymentUsesExpressOrderFinalTotal() {
        Order order = orderService.placeExpressOrder(
                customer,
                "r1",
                items,
                "Downtown",
                "Main Street, Building 12",
                new BigDecimal("3.00"));

        PaymentService paymentService =
                new CashPaymentService(orderRepository);

        Payment payment = paymentService.pay(
                order.getId(), new BigDecimal("30.00"));

        assertAmount("29.00", payment.getAmountDue());
        assertAmount("1.00", payment.getChange());

        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());

        assertSame(payment, order.getPayment());
    }
}