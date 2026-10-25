package com.fooddelivery.service;

import java.util.List;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.strategy.DriverSelectionStrategy;

public class DriverAssignmentService {

    private final DriverRepository driverRepository;
    private final OrderRepository orderRepository;

    public DriverAssignmentService(
            DriverRepository driverRepository,
            OrderRepository orderRepository) {

        if (driverRepository == null || orderRepository == null) {
            throw new IllegalArgumentException(
                    "Driver and order repositories are required.");
        }

        this.driverRepository = driverRepository;
        this.orderRepository = orderRepository;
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

        List<Driver> eligibleDrivers =
                driverRepository.findAvailable();

        if (eligibleDrivers.isEmpty()) {
            throw new IllegalStateException(
                    "No available drivers.");
        }

        Restaurant restaurant = order.getRestaurant();

        Driver selectedDriver = strategy.selectDriver(
                List.copyOf(eligibleDrivers),
                restaurant.getX(),
                restaurant.getY());

        if (selectedDriver == null
                || !eligibleDrivers.contains(selectedDriver)
                || !selectedDriver.isAvailable()) {

            throw new IllegalStateException(
                    "Strategy did not select an eligible available driver.");
        }

        order.assignDriver(selectedDriver);

        return selectedDriver;
    }
}