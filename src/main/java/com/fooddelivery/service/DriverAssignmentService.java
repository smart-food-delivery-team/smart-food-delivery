package com.fooddelivery.service;

import java.util.ArrayList;
import java.util.List;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.strategy.DriverSelectionStrategy;

public class DriverAssignmentService {

    private final DriverRepository driverRepository;
    private final OrderRepository orderRepository;
    private final NotificationManager notificationManager;

    public DriverAssignmentService(
            DriverRepository driverRepository,
            OrderRepository orderRepository,
            NotificationManager notificationManager) {

        if (driverRepository == null
                || orderRepository == null
                || notificationManager == null) {

            throw new IllegalArgumentException(
                    "Driver, order repositories and notification manager are required.");
        }

        this.driverRepository = driverRepository;
        this.orderRepository = orderRepository;
        this.notificationManager = notificationManager;
    }

    public Driver assignDriver(
            String orderId,
            DriverSelectionStrategy strategy) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "Order ID is required.");
        }

        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Driver selection strategy is required.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found."));

        if (order.getAssignedDriver() != null) {
            throw new IllegalStateException(
                    "Order already has an assigned driver.");
        }

        if (order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.DELIVERED
                || order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {

            throw new IllegalStateException(
                    "Cannot assign a driver to an order in status "
                            + order.getStatus() + ".");
        }

        List<Driver> eligibleDrivers = new ArrayList<>();

        for (Driver driver : driverRepository.findAvailable()) {
            if (driver.canDeliver(
                    order.getDeliveryDistanceKm(),
                    order.getTotalItemQuantity())) {

                eligibleDrivers.add(driver);
            }
        }

        if (eligibleDrivers.isEmpty()) {
            throw new IllegalStateException(
                    "No eligible available drivers for this order.");
        }

        Restaurant restaurant = order.getRestaurant();

        Driver selectedDriver = strategy.selectDriver(
                List.copyOf(eligibleDrivers),
                restaurant.getX(),
                restaurant.getY());

        if (selectedDriver == null
                || !eligibleDrivers.contains(selectedDriver)
                || !selectedDriver.canDeliver(
                        order.getDeliveryDistanceKm(),
                        order.getTotalItemQuantity())) {

            throw new IllegalStateException(
                    "Strategy did not select an eligible available driver.");
        }

        order.assignDriver(selectedDriver);

        orderRepository.save();
        driverRepository.save();

        notificationManager.notifyDriverAssigned(
                order, selectedDriver);

        return selectedDriver;
    }
}