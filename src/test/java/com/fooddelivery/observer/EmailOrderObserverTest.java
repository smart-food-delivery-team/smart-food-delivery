package com.fooddelivery.observer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.service.EmailService;

public class EmailOrderObserverTest {

    private EmailService emailService;
    private EmailOrderObserver observer;
    private NotificationManager notificationManager;

    private Restaurant restaurant;
    private MenuItem pizza;
    private Order order;

    @BeforeEach
    void setUp() {
        emailService = mock(EmailService.class);

        observer = new EmailOrderObserver(
                emailService,
                Map.of("customer1", "customer1@example.com"),
                Runnable::run);

        notificationManager = new NotificationManager();
        notificationManager.addObserver(observer);

        restaurant = new Restaurant(
                "r1", "Pizza Palace", true);

        pizza = new MenuItem(
                "m1", "Pizza", 10.5, true);

        restaurant.addMenuItem(pizza);

        order = createOrder("o1", "customer1");
    }

    private Order createOrder(
            String orderId,
            String username) {

        User customer = new User(
                username,
                "customer123",
                UserRole.CUSTOMER);

        return new Order(
                orderId,
                customer,
                restaurant,
                List.of(new OrderItem(pizza, 2)),
                "Downtown",
                "Main Street, Building 12");
    }

    @Test
    void statusChangeSendsEmailWithOrderDetails() {
        order.setStatus(OrderStatus.CONFIRMED);

        notificationManager.notifyStatusChanged(
                order, OrderStatus.CONFIRMED);

        ArgumentCaptor<String> body =
                ArgumentCaptor.forClass(String.class);

        verify(emailService).sendEmail(
                eq("customer1@example.com"),
                eq("Order o1: CONFIRMED"),
                body.capture());

        assertTrue(body.getValue().contains("customer1"));
        assertTrue(body.getValue().contains("Order ID: o1"));
        assertTrue(body.getValue().contains("Pizza Palace"));

        assertTrue(body.getValue().contains(
                "Total: " + order.getTotal().toPlainString()));

        assertTrue(body.getValue().contains(
                "Main Street, Building 12"));

        assertTrue(body.getValue().contains(
                "New status: CONFIRMED"));

        verifyNoMoreInteractions(emailService);
    }

    @Test
    void driverAssignmentSendsDriverName() {
        Driver driver = new Driver(
                "d1", "Ahmad", 2, 0, 30);

        order.assignDriver(driver);

        notificationManager.notifyDriverAssigned(
                order, driver);

        verify(emailService).sendEmail(
                eq("customer1@example.com"),
                eq("Driver assigned to order o1"),
                contains("Assigned driver: Ahmad"));

        verifyNoMoreInteractions(emailService);
    }

    @Test
    void completedDeliverySendsDeliveredNotification() {
        Driver driver = new Driver(
                "d1", "Ahmad", 2, 0, 30);

        order.assignDriver(driver);

        order.setStatus(OrderStatus.CONFIRMED);
        order.setStatus(OrderStatus.PREPARING);
        order.setStatus(OrderStatus.READY);
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);

        order.recordPayment(new Payment(
                "p1",
                order.getId(),
                order.getTotal(),
                order.getTotal()));

        order.setStatus(OrderStatus.DELIVERED);

        notificationManager.notifyStatusChanged(
                order, OrderStatus.DELIVERED);

        verify(emailService).sendEmail(
                eq("customer1@example.com"),
                eq("Order o1: DELIVERED"),
                contains("New status: DELIVERED"));

        verifyNoMoreInteractions(emailService);
    }

    @Test
    void customerWithoutConfiguredEmailDoesNotReceiveEmail() {
        Order otherOrder = createOrder(
                "o2", "unconfiguredCustomer");

        otherOrder.setStatus(OrderStatus.CONFIRMED);

        notificationManager.notifyStatusChanged(
                otherOrder, OrderStatus.CONFIRMED);

        verifyNoInteractions(emailService);
    }

    @Test
    void notificationGoesOnlyToTheOrderOwner() {
        EmailOrderObserver multipleCustomers =
                new EmailOrderObserver(
                        emailService,
                        Map.of(
                                "customer1", "customer1@example.com",
                                "customer2", "customer2@example.com"),
                        Runnable::run);

        Order secondOrder = createOrder(
                "o2", "customer2");

        secondOrder.setStatus(OrderStatus.CONFIRMED);

        multipleCustomers.onOrderStatusChanged(
                secondOrder, OrderStatus.CONFIRMED);

        verify(emailService).sendEmail(
                eq("customer2@example.com"),
                eq("Order o2: CONFIRMED"),
                contains("Hello customer2,"));

        verifyNoMoreInteractions(emailService);
    }

    @Test
    void emailFailureDoesNotUndoOrderStatusChange() {
        doThrow(new IllegalStateException(
                "Mail server unavailable."))
                .when(emailService)
                .sendEmail(
                        anyString(),
                        anyString(),
                        anyString());

        order.setStatus(OrderStatus.CONFIRMED);

        assertDoesNotThrow(
                () -> notificationManager.notifyStatusChanged(
                        order, OrderStatus.CONFIRMED));

        assertEquals(
                OrderStatus.CONFIRMED,
                order.getStatus());

        verify(emailService).sendEmail(
                eq("customer1@example.com"),
                eq("Order o1: CONFIRMED"),
                anyString());
    }
}