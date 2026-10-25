package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;
import com.fooddelivery.strategy.DriverSelectionStrategy;

class NotificationMockitoTest {

    private NotificationManager notificationManagerMock;
    private DriverAssignmentService driverAssignmentService;
    private OrderService orderService;
    private DriverRepository driverRepositoryMock;
    private OrderRepository orderRepositoryMock;
    private RestaurantRepository restaurantRepositoryMock;
    private DriverSelectionStrategy strategyMock;

    @BeforeEach
    void setUp() {
        notificationManagerMock = mock(NotificationManager.class);
        driverRepositoryMock = mock(DriverRepository.class);
        orderRepositoryMock = mock(OrderRepository.class);
        restaurantRepositoryMock = mock(RestaurantRepository.class);
        strategyMock = mock(DriverSelectionStrategy.class);

        driverAssignmentService = new DriverAssignmentService(
                driverRepositoryMock, orderRepositoryMock, notificationManagerMock);
        
        orderService = new OrderService(
                orderRepositoryMock, restaurantRepositoryMock, notificationManagerMock);
    }

    @Test
    void testNotificationFiresOnSuccessfulDriverAssignment() {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn("order1");
        when(order.getStatus()).thenReturn(OrderStatus.CONFIRMED);
        when(order.getAssignedDriver()).thenReturn(null);
        when(orderRepositoryMock.findById("order1")).thenReturn(Optional.of(order));

        Driver driver = new Driver("d1", "Ahmad", 2, 0, 10);
        when(driverRepositoryMock.findAvailable()).thenReturn(List.of(driver));
        when(strategyMock.selectDriver(any(), anyInt(), anyInt())).thenReturn(driver);

        driverAssignmentService.assignDriver("order1", strategyMock);

        verify(notificationManagerMock, times(1)).notifyDriverAssigned(eq(order), eq(driver));
    }

    @Test
    void testNotificationSuppressedOnFailedDriverAssignment() {
        Order order = mock(Order.class);
        when(order.getStatus()).thenReturn(OrderStatus.CANCELLED);
        when(orderRepositoryMock.findById("order1")).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () -> {
            driverAssignmentService.assignDriver("order1", strategyMock);
        });

        verify(notificationManagerMock, never()).notifyDriverAssigned(any(), any());
    }

    @Test
    void testNotificationFiresOnSuccessfulStatusUpdate() {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn("order1");
        when(orderRepositoryMock.findById("order1")).thenReturn(Optional.of(order));

        orderService.updateOrderStatus(order, OrderStatus.CONFIRMED);

        verify(notificationManagerMock).notifyStatusChanged(eq(order), eq(OrderStatus.CONFIRMED));
    }

    @Test
    void testNotificationSuppressedOnFailedStatusUpdate() {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn("order1");
        when(orderRepositoryMock.findById("order1")).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () -> {
            orderService.updateOrderStatus(order, OrderStatus.OUT_FOR_DELIVERY);
        });

        verify(notificationManagerMock, never()).notifyStatusChanged(any(), any());
    }
}