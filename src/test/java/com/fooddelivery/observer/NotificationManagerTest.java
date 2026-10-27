package com.fooddelivery.observer;

import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;

public class NotificationManagerTest {

    private NotificationManager notificationManager;
    private OrderObserver observer;
    private Order order;

    @BeforeEach
    void setUp() {
        notificationManager = new NotificationManager();

        observer = mock(OrderObserver.class);
        order = mock(Order.class);

        notificationManager.addObserver(observer);
    }

    @Test
    void statusChangeIsSentToSubscribedObserver() {
        notificationManager.notifyStatusChanged(
                order, OrderStatus.CONFIRMED);

        verify(observer).onOrderStatusChanged(
                order, OrderStatus.CONFIRMED);

        verifyNoMoreInteractions(observer);
    }

    @Test
    void driverAssignmentIsSentToSubscribedObserver() {
        Driver driver = new Driver(
                "d1", "Ahmad", 2, 0, 30);

        notificationManager.notifyDriverAssigned(order, driver);

        verify(observer).onDriverAssigned(order, driver);

        verifyNoMoreInteractions(observer);
    }

    @Test
    void allSubscribedObserversReceiveStatusChange() {
        OrderObserver secondObserver = mock(OrderObserver.class);

        notificationManager.addObserver(secondObserver);

        notificationManager.notifyStatusChanged(
                order, OrderStatus.DELIVERED);

        verify(observer).onOrderStatusChanged(
                order, OrderStatus.DELIVERED);

        verify(secondObserver).onOrderStatusChanged(
                order, OrderStatus.DELIVERED);
    }

    @Test
    void removedObserverDoesNotReceiveFurtherEvents() {
        OrderObserver remainingObserver = mock(OrderObserver.class);

        notificationManager.addObserver(remainingObserver);
        notificationManager.removeObserver(observer);

        Driver driver = new Driver(
                "d1", "Ahmad", 2, 0, 30);

        notificationManager.notifyStatusChanged(
                order, OrderStatus.OUT_FOR_DELIVERY);

        notificationManager.notifyDriverAssigned(order, driver);

        verifyNoInteractions(observer);

        verify(remainingObserver).onOrderStatusChanged(
                order, OrderStatus.OUT_FOR_DELIVERY);

        verify(remainingObserver).onDriverAssigned(order, driver);
    }
}