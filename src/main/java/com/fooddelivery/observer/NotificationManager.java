package com.fooddelivery.observer;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import java.util.ArrayList;
import java.util.List;

public class NotificationManager {
    private final List<OrderObserver> observers = new ArrayList<>();

   

    public void addObserver(OrderObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(OrderObserver observer) {
        observers.remove(observer);
    }

    public void notifyStatusChanged(Order order, OrderStatus newStatus) {
        for (OrderObserver observer : observers) {
            observer.onOrderStatusChanged(order, newStatus);
        }
    }

    public void notifyDriverAssigned(Order order, Driver driver) {
        for (OrderObserver observer : observers) {
            observer.onDriverAssigned(order, driver);
        }
    }
}