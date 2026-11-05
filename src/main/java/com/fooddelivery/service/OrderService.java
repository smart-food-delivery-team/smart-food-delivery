package com.fooddelivery.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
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
import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class OrderService {

    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final NotificationManager notificationManager;

    public OrderService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            NotificationManager notificationManager) {

        if (orderRepository == null
                || restaurantRepository == null
                || notificationManager == null) {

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

        return placeOrder(
                customer,
                restaurantId,
                items,
                deliveryZone,
                deliveryAddress,
                calculateDistanceForZone(deliveryZone),
                new DistanceBasedDeliveryFeeStrategy(),
                new PricingStrategy.RegularPricingStrategy());
    }

    public Order placeOrder(
            User customer,
            String restaurantId,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            double distanceKm,
            DeliveryFeeStrategy deliveryFeeStrategy,
            PricingStrategy pricingStrategy) {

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
                deliveryAddress.trim(),
                distanceKm,
                deliveryFeeStrategy,
                pricingStrategy);

        return validateAndSave(order);
    }

    private Order validateAndSave(Order order) {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Order is required.");
        }

        Restaurant restaurant = restaurantRepository
                .findById(order.getRestaurant().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Restaurant not found."));

        if (restaurant != order.getRestaurant()) {
            throw new IllegalArgumentException(
                    "Order must use the restaurant stored in the repository.");
        }

        if (!restaurant.isOpen()) {
            throw new IllegalArgumentException(
                    "Restaurant is closed.");
        }

        if (!restaurant.isZoneAllowed(order.getDeliveryZone())) {
            throw new IllegalArgumentException(
                    "Delivery address is out of the restaurant's allowed zones.");
        }

        double configuredMinimum = restaurant.getMinOrderAmount();

        if (!Double.isFinite(configuredMinimum)
                || configuredMinimum < 0) {

            throw new IllegalArgumentException(
                    "Restaurant minimum order amount must be valid and nonnegative.");
        }

        BigDecimal minimumAmount =
                BigDecimal.valueOf(configuredMinimum);

        if (order.getSubtotal().compareTo(minimumAmount) < 0) {
            throw new IllegalArgumentException(
                    "Order total is less than the restaurant's minimum "
                            + "order amount ("
                            + minimumAmount.toPlainString() + ").");
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "A new order must have PENDING status.");
        }

        orderRepository.add(order);

        return order;
    }

    // Compatibility with the current order screen.
    public void placeOrderDirectly(Order order) {
        validateAndSave(order);
    }

    public Order placeOrderDirectly1(Order order) {
        return validateAndSave(order);
    }

    public  double calculateDistanceForZone(String zone) {
        if (zone == null) {
            return 2.0;
        }

        switch (zone.trim().toLowerCase(Locale.ROOT)) {
            case "center":
            case "downtown":
                return 2.0;

            case "suburbs":
                return 5.0;

            case "outskirts":
            case "remote":
                return 8.0;

            default:
                return 3.0;
        }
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

        order.setStatus(nextStatus);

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