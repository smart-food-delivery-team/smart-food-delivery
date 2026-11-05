package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.PaymentStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.persistence.OrderRepository;

public class CashPaymentMockitoTest {

    private OrderRepository orderRepository;
    private PaymentService paymentService;
    private Order order;

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        paymentService = new CashPaymentService(orderRepository);

        User customer = new User(
                "customer1",
                "customer123",
                UserRole.CUSTOMER);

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
                "Downtown",
                "Main Street, Building 12");
    }

    @Test
    void validPaymentIsRecordedOnRetrievedOrder() {
        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        Payment payment = paymentService.pay(
                "o1", order.getTotal());

        verify(orderRepository).findById("o1");

        assertSame(payment, order.getPayment());
        assertEquals("o1", payment.getOrderId());

        assertEquals(
                0,
                order.getTotal().compareTo(payment.getAmountDue()));

        assertEquals(
                0,
                payment.getChange().compareTo(BigDecimal.ZERO));

        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());
    }

    @Test
    void unknownOrderIsRejected() {
        when(orderRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "missing", new BigDecimal("30.00")));

        verify(orderRepository).findById("missing");

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());
    }

    @Test
    void insufficientCashDoesNotRecordPayment() {
        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        BigDecimal insufficientCash =
                order.getTotal().subtract(new BigDecimal("0.01"));

        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "o1", insufficientCash));

        verify(orderRepository).findById("o1");

        assertNull(order.getPayment());

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());
    }

    @Test
    void cancelledOrderCannotBePaid() {
        order.setStatus(OrderStatus.CANCELLED);

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        assertThrows(
                IllegalStateException.class,
                () -> paymentService.pay(
                        "o1", order.getTotal()));

        verify(orderRepository).findById("o1");

        assertNull(order.getPayment());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void blankOrderIdIsRejectedBeforeRepositoryLookup() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "   ", new BigDecimal("30.00")));

        verifyNoInteractions(orderRepository);
    }
}