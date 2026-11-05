package com.fooddelivery.observer;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;

public class ConsoleOrderObserver implements OrderObserver {

    @Override
    public void onOrderStatusChanged(
            Order order,
            OrderStatus newStatus) {

        String message =
                "Order: " + order.getId()
                        + " | Status: " + newStatus;

        notifyCustomer(order, message);
        notifyRestaurant(order, message);

        Driver driver = order.getAssignedDriver();

        if (driver != null) {
            notifyDriver(driver, message);
        }
    }

    @Override
    public void onDriverAssigned(
            Order order,
            Driver driver) {

        String message =
                "Order: " + order.getId()
                        + " | Assigned driver: "
                        + driver.getName();

        notifyCustomer(order, message);
        notifyRestaurant(order, message);
        notifyDriver(driver, message);
    }

    private void notifyCustomer(
            Order order,
            String message) {

        System.out.println(
                "[Customer Notification]"
                        + " To: "
                        + order.getCustomer().getUsername()
                        + " | " + message);
    }

    private void notifyRestaurant(
            Order order,
            String message) {

        System.out.println(
                "[Restaurant Notification]"
                        + " To: "
                        + order.getRestaurant().getName()
                        + " | " + message);
    }

    private void notifyDriver(
            Driver driver,
            String message) {

        System.out.println(
                "[Driver Notification]"
                        + " To: "
                        + driver.getName()
                        + " | " + message);
    }
}