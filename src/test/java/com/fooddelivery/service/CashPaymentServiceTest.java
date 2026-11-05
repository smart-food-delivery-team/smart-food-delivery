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
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.PaymentStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.persistence.OrderRepository;

public class CashPaymentServiceTest {

    private OrderRepository orderRepository;
    private PaymentService paymentService;
    private Order order;

    @BeforeEach
    void setUp() {
        orderRepository = new OrderRepository();

        paymentService = new CashPaymentService(orderRepository);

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
                "Downtown",
                "Main Street, Building 12");

        orderRepository.add(order);
    }

    @Test
    void newOrderStartsUnpaid() {
        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertNull(order.getPayment());
    }

    @Test
    void exactPaymentIsRecordedOnStoredOrder() {
        Payment payment = paymentService.pay(
                "o1", new BigDecimal("26.00"));

        Order storedOrder = orderRepository.findById("o1")
                .orElseThrow();

        assertFalse(payment.getId().isBlank());
        assertEquals("o1", payment.getOrderId());

        assertEquals(
                new BigDecimal("26.00"),
                payment.getAmountDue());

        assertEquals(
                new BigDecimal("26.00"),
                payment.getAmountReceived());

        assertEquals(
                new BigDecimal("0.00"),
                payment.getChange());

        assertSame(payment, storedOrder.getPayment());

        assertEquals(
                PaymentStatus.PAID,
                storedOrder.getPaymentStatus());

        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    void extraCashProducesCorrectChange() {
        Payment payment = paymentService.pay(
                "o1", new BigDecimal("30.00"));

        assertEquals(
                new BigDecimal("4.00"),
                payment.getChange());

        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());
    }

    @Test
    void insufficientCashLeavesOrderUnpaid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "o1", new BigDecimal("25.99")));

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertNull(order.getPayment());
    }

    @Test
    void negativeCashLeavesOrderUnpaid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "o1", new BigDecimal("-5.00")));

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertNull(order.getPayment());
    }

    @Test
    void nullCashLeavesOrderUnpaid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay("o1", null));

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertNull(order.getPayment());
    }

    @Test
    void fractionalCentLeavesOrderUnpaid() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "o1", new BigDecimal("30.001")));

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertNull(order.getPayment());
    }

    @Test
    void duplicatePaymentIsRejectedAndOriginalReceiptIsKept() {
        Payment original = paymentService.pay(
                "o1", new BigDecimal("30.00"));

        assertThrows(
                IllegalStateException.class,
                () -> paymentService.pay(
                        "o1", new BigDecimal("35.00")));

        assertSame(original, order.getPayment());

        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());
    }

    @Test
    void cancelledOrderCannotBePaid() {
        order.setStatus(OrderStatus.CANCELLED);

        assertThrows(
                IllegalStateException.class,
                () -> paymentService.pay(
                        "o1", new BigDecimal("30.00")));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertNull(order.getPayment());
    }

    @Test
    void paidPendingOrderCannotBeCancelledWithoutRefund() {
        Payment payment = paymentService.pay(
                "o1", new BigDecimal("30.00"));

        assertThrows(
                IllegalStateException.class,
                () -> order.setStatus(OrderStatus.CANCELLED));

        assertEquals(OrderStatus.PENDING, order.getStatus());

        assertEquals(
                PaymentStatus.PAID,
                order.getPaymentStatus());

        assertSame(payment, order.getPayment());
    }

    @Test
    void unknownOrderIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "unknown", new BigDecimal("30.00")));

        assertEquals(
                PaymentStatus.UNPAID,
                order.getPaymentStatus());

        assertNull(order.getPayment());
    }

    @Test
    void blankOrderIdIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.pay(
                        "   ", new BigDecimal("30.00")));

        assertNull(order.getPayment());
    }
}