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

    private void moveToDelivered() {
        order.setStatus(OrderStatus.CONFIRMED);
        order.setStatus(OrderStatus.PREPARING);
        order.setStatus(OrderStatus.READY);
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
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

        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, order.getStatus());

        order.setStatus(OrderStatus.DELIVERED);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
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

            assertEquals(OrderStatus.DELIVERED, order.getStatus());
        }
    }

    @Test
    void cancelledOrderRejectsEveryStatusChange() {
        order.setStatus(OrderStatus.CANCELLED);

        for (OrderStatus nextStatus : OrderStatus.values()) {
            assertThrows(
                    IllegalStateException.class,
                    () -> order.setStatus(nextStatus));

            assertEquals(OrderStatus.CANCELLED, order.getStatus());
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