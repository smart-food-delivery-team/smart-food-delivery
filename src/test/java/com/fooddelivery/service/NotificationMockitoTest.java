package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.BicycleDriver;
import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;
import com.fooddelivery.strategy.DriverSelectionStrategy;

public class NotificationMockitoTest {

    private NotificationManager notificationManager;
    private DriverAssignmentService assignmentService;
    private OrderService orderService;

    private DriverRepository driverRepository;
    private OrderRepository orderRepository;
    private RestaurantRepository restaurantRepository;
    private DriverSelectionStrategy strategy;

    @BeforeEach
    void setUp() {
        notificationManager = mock(NotificationManager.class);
        driverRepository = mock(DriverRepository.class);
        orderRepository = mock(OrderRepository.class);
        restaurantRepository = mock(RestaurantRepository.class);
        strategy = mock(DriverSelectionStrategy.class);

        assignmentService = new DriverAssignmentService(
                driverRepository,
                orderRepository,
                notificationManager);

        orderService = new OrderService(
                orderRepository,
                restaurantRepository,
                notificationManager);
    }

    @Test
    void notificationFiresOnSuccessfulDriverAssignment() {
        Order order = mock(Order.class);

        Restaurant restaurant = new Restaurant(
                "r1", "Test Restaurant", true, 3, 5);

        Driver driver = new BicycleDriver(
                "d1", "Ahmad", 2, 0, 15, 5, 6);

        when(order.getStatus()).thenReturn(OrderStatus.CONFIRMED);
        when(order.getRestaurant()).thenReturn(restaurant);
        when(order.getDeliveryDistanceKm()).thenReturn(2.0);
        when(order.getTotalItemQuantity()).thenReturn(3);

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        when(driverRepository.findAvailable())
                .thenReturn(List.of(driver));

        when(strategy.selectDriver(
                anyList(), anyDouble(), anyDouble()))
                .thenReturn(driver);

        Driver selected = assignmentService.assignDriver(
                "o1", strategy);

        assertSame(driver, selected);

        verify(strategy).selectDriver(
                eq(List.of(driver)),
                eq(3.0),
                eq(5.0));

        var sequence = inOrder(order, notificationManager);

        sequence.verify(order).assignDriver(driver);

        sequence.verify(notificationManager)
                .notifyDriverAssigned(order, driver);

        verifyNoMoreInteractions(notificationManager);
    }

    @Test
    void cancelledOrderDoesNotGenerateAssignmentNotification() {
        Order order = mock(Order.class);

        when(order.getStatus()).thenReturn(OrderStatus.CANCELLED);

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        "o1", strategy));

        verify(order, never()).assignDriver(any());
        verifyNoInteractions(notificationManager);
        verifyNoInteractions(strategy);
    }

    @Test
    void noAvailableDriversDoesNotGenerateNotification() {
        Order order = mock(Order.class);

        when(order.getStatus()).thenReturn(OrderStatus.CONFIRMED);

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        when(driverRepository.findAvailable())
                .thenReturn(List.of());

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        "o1", strategy));

        verify(order, never()).assignDriver(any());
        verifyNoInteractions(notificationManager);
        verifyNoInteractions(strategy);
    }

    @Test
    void ineligibleDriverDoesNotGenerateNotification() {
        Order order = mock(Order.class);

        Driver bicycle = new BicycleDriver(
                "b1", "Ahmad", 0, 0, 15, 5, 6);

        when(order.getStatus()).thenReturn(OrderStatus.CONFIRMED);
        when(order.getDeliveryDistanceKm()).thenReturn(10.0);
        when(order.getTotalItemQuantity()).thenReturn(2);

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        when(driverRepository.findAvailable())
                .thenReturn(List.of(bicycle));

        assertThrows(
                IllegalStateException.class,
                () -> assignmentService.assignDriver(
                        "o1", strategy));

        assertTrue(bicycle.isAvailable());

        verify(order, never()).assignDriver(any());
        verifyNoInteractions(notificationManager);
        verifyNoInteractions(strategy);
    }

    @Test
    void notificationFiresAfterSuccessfulStatusUpdate() {
        Order order = mock(Order.class);

        when(order.getId()).thenReturn("o1");

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        orderService.updateOrderStatus(
                order, OrderStatus.CONFIRMED);

        var sequence = inOrder(order, notificationManager);

        sequence.verify(order).setStatus(OrderStatus.CONFIRMED);

        sequence.verify(notificationManager)
                .notifyStatusChanged(
                        order, OrderStatus.CONFIRMED);

        verifyNoMoreInteractions(notificationManager);
    }

    @Test
    void deliveryWithoutDriverDoesNotGenerateNotification() {
        Order order = mock(Order.class);

        when(order.getId()).thenReturn("o1");

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(
                        order, OrderStatus.OUT_FOR_DELIVERY));

        verify(order, never()).setStatus(any());
        verifyNoInteractions(notificationManager);
    }

    @Test
    void rejectedTransitionDoesNotGenerateNotification() {
        Order order = mock(Order.class);

        when(order.getId()).thenReturn("o1");

        when(orderRepository.findById("o1"))
                .thenReturn(Optional.of(order));

        doThrow(new IllegalStateException(
                "Invalid order status transition."))
                .when(order).setStatus(OrderStatus.READY);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(
                        order, OrderStatus.READY));

        verifyNoInteractions(notificationManager);
    }
}