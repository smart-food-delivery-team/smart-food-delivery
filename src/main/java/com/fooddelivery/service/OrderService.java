package com.fooddelivery.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;

public class OrderService {

    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final NotificationManager notificationManager; // 1. إضافة مدير الإشعارات

    public OrderService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            NotificationManager notificationManager) { // 2. حقنه عبر الـ Constructor

        if (orderRepository == null || restaurantRepository == null || notificationManager == null) {
            throw new IllegalArgumentException(
                    "Order, restaurant repositories and notification manager are required.");
        }

        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.notificationManager = notificationManager;
    }

    public Order placeOrder(
            User customer,
            String restaurantId,
            List<OrderItem> items,
            String deliveryAddress) {

        return placeOrder(
                customer,
                restaurantId,
                items,
                deliveryAddress,
                deliveryAddress);
    }

    public Order placeOrder(
            User customer,
            String restaurantId,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress) {

        if (restaurantId == null || restaurantId.isBlank()) {
            throw new IllegalArgumentException(
                    "Restaurant ID is required.");
        }

        if (deliveryAddress == null || deliveryAddress.isBlank()) {
            throw new IllegalArgumentException(
                    "Delivery address cannot be empty.");
        }

        if (deliveryZone == null || deliveryZone.isBlank()) {
            throw new IllegalArgumentException(
                    "Delivery zone is required.");
        }

        Restaurant restaurant = restaurantRepository
                .findById(restaurantId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Restaurant not found."));

        String zone = deliveryZone.trim();
        String address = deliveryAddress.trim();

        if (!restaurant.isZoneAllowed(zone)) {
            throw new IllegalArgumentException(
                    "Delivery address is out of the restaurant's allowed zones.");
        }

        Order order = new Order(
                UUID.randomUUID().toString(),
                customer,
                restaurant,
                items,
                zone,
                address);

        double configuredMinimum = restaurant.getMinOrderAmount();

        if (!Double.isFinite(configuredMinimum)
                || configuredMinimum < 0) {
            throw new IllegalArgumentException(
                    "Restaurant minimum order amount must be valid and nonnegative.");
        }

        BigDecimal minimumAmount =
                BigDecimal.valueOf(configuredMinimum);

        if (order.getTotal().compareTo(minimumAmount) < 0) {
            throw new IllegalArgumentException(
                    "Order total is less than the restaurant's minimum "
                            + "order amount ("
                            + minimumAmount.toPlainString() + ").");
        }

        orderRepository.add(order);

        return order;
    }

    public void confirmOrder(Order order) {
        updateOrderStatus(order, OrderStatus.CONFIRMED);
    }

    public void startPreparing(Order order) {
        updateOrderStatus(order, OrderStatus.PREPARING);
    }

    public void cancelOrder(Order order) {
        updateOrderStatus(order, OrderStatus.CANCELLED);
    }

    public void updateOrderStatus(
            Order order,
            OrderStatus nextStatus) {

        requireSavedOrder(order);

        if (nextStatus == null) {
            throw new IllegalArgumentException(
                    "Order status is required.");
        }

        if (nextStatus == OrderStatus.OUT_FOR_DELIVERY
                && order.getAssignedDriver() == null) {
            throw new IllegalStateException(
                    "Assign a driver before sending the order for delivery.");
        }

        // تحديث الحالة بنجاح
        order.setStatus(nextStatus);

        // 3. إرسال الإشعار عبر الـ Observer Pattern حصراً عند نجاح العملية وتجاوز شروط التحقق
        notificationManager.notifyStatusChanged(order, nextStatus);
    }

    public List<Order> getCustomerOrders(User customer) {
        if (customer == null
                || customer.getRole() != UserRole.CUSTOMER) {
            throw new IllegalArgumentException(
                    "A customer account is required.");
        }

        return orderRepository.findByCustomerUsername(
                customer.getUsername());
    }

    private void requireSavedOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Order is required.");
        }

        Order savedOrder = orderRepository.findById(order.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found."));

        if (savedOrder != order) {
            throw new IllegalArgumentException(
                    "Order must be the instance stored in the repository.");
        }
    }
}