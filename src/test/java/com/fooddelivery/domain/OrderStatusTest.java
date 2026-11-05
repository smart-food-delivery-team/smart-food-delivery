package com.fooddelivery.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class OrderStatusTest {

    private Order order;

    @BeforeEach
    void setUp() {
        User customer = new User(
                "customer1", "customer123", UserRole.CUSTOMER);

        Restaurant restaurant = new Restaurant(
                "r1", "Pizza Palace", true);

        MenuItem pizza = new MenuItem(
                "m1", "Pizza", 10.5, true);

        restaurant.addMenuItem(pizza);

        order = new Order(
                "o1",
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 2)),
                "Downtown");
    }

    private void recordPayment() {
        Payment payment = new Payment(
                "p1",
                order.getId(),
                order.getTotal(),
                order.getTotal());

        order.recordPayment(payment);
    }

    private void moveToOutForDelivery() {
        order.setStatus(OrderStatus.CONFIRMED);
        order.setStatus(OrderStatus.PREPARING);
        order.setStatus(OrderStatus.READY);

        order.assignDriver(
                new Driver("d1", "Ahmad", 2, 0, 30));

        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
    }

    private void moveToDelivered() {
        moveToOutForDelivery();
        recordPayment();
        order.setStatus(OrderStatus.DELIVERED);
    }

    @Test
    void validLifecycleIsAccepted() {
        order.setStatus(OrderStatus.CONFIRMED);
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());

        order.setStatus(OrderStatus.PREPARING);
        assertEquals(OrderStatus.PREPARING, order.getStatus());

        order.setStatus(OrderStatus.READY);
        assertEquals(OrderStatus.READY, order.getStatus());

        order.assignDriver(
                new Driver("d1", "Ahmad", 2, 0, 30));

        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
        assertEquals(
                OrderStatus.OUT_FOR_DELIVERY,
                order.getStatus());

        recordPayment();

        order.setStatus(OrderStatus.DELIVERED);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());
    }

    @Test
    void unpaidOrderCannotBeDelivered() {
        moveToOutForDelivery();

        Driver driver = order.getAssignedDriver();

        assertThrows(
                IllegalStateException.class,
                () -> order.setStatus(OrderStatus.DELIVERED));

        assertEquals(
                OrderStatus.OUT_FOR_DELIVERY,
                order.getStatus());

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertFalse(driver.isAvailable());
    }

    @Test
    void paymentAfterRejectedDeliveryAllowsCompletion() {
        moveToOutForDelivery();

        assertThrows(
                IllegalStateException.class,
                () -> order.setStatus(OrderStatus.DELIVERED));

        recordPayment();
        order.setStatus(OrderStatus.DELIVERED);

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());

        assertTrue(order.getAssignedDriver().isAvailable());
    }

    @Test
    void pendingOrderCannotJumpToReady() {
        assertThrows(
                IllegalStateException.class,
                () -> order.setStatus(OrderStatus.READY));

        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    void preparingOrderCannotMoveBackward() {
        order.setStatus(OrderStatus.CONFIRMED);
        order.setStatus(OrderStatus.PREPARING);

        assertThrows(
                IllegalStateException.class,
                () -> order.setStatus(OrderStatus.CONFIRMED));

        assertEquals(OrderStatus.PREPARING, order.getStatus());
    }

    @Test
    void confirmedOrderCannotBeCancelled() {
        order.setStatus(OrderStatus.CONFIRMED);

        assertThrows(
                IllegalStateException.class,
                () -> order.setStatus(OrderStatus.CANCELLED));

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void deliveredOrderRejectsEveryStatusChange() {
        moveToDelivered();

        for (OrderStatus nextStatus : OrderStatus.values()) {
            assertThrows(
                    IllegalStateException.class,
                    () -> order.setStatus(nextStatus));

            assertEquals(
                    OrderStatus.DELIVERED,
                    order.getStatus());
        }
    }

    @Test
    void cancelledOrderRejectsEveryStatusChange() {
        order.setStatus(OrderStatus.CANCELLED);

        for (OrderStatus nextStatus : OrderStatus.values()) {
            assertThrows(
                    IllegalStateException.class,
                    () -> order.setStatus(nextStatus));

            assertEquals(
                    OrderStatus.CANCELLED,
                    order.getStatus());
        }
    }

    @Test
    void nullStatusIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> order.setStatus(null));

        assertEquals(OrderStatus.PENDING, order.getStatus());
    }
}