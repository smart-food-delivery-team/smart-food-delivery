package com.fooddelivery.observer;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;

public class ConsoleOrderObserver implements OrderObserver {

    @Override
    public void onOrderStatusChanged(
            Order order,
            OrderStatus newStatus) {

        System.out.println(
                "[Order Notification]"
                        + " Customer: "
                        + order.getCustomer().getUsername()
                        + " | Order: " + order.getId()
                        + " | Status: " + newStatus);
    }

    @Override
    public void onDriverAssigned(
            Order order,
            Driver driver) {

        System.out.println(
                "[Driver Notification]"
                        + " Customer: "
                        + order.getCustomer().getUsername()
                        + " | Order: " + order.getId()
                        + " | Driver: " + driver.getName());
    }
}