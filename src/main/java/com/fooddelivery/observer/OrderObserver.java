package com.fooddelivery.observer;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;

public interface OrderObserver {
    void onOrderStatusChanged(Order order, OrderStatus newStatus);
    void onDriverAssigned(Order order, Driver driver);
}