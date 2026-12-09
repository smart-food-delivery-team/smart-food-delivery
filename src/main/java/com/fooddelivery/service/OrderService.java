package com.fooddelivery.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.fooddelivery.domain.ExpressOrder;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.ScheduledOrder;
import com.fooddelivery.domain.StandardOrder;
import com.fooddelivery.domain.User;
import com.fooddelivery.domain.UserRole;
import com.fooddelivery.observer.NotificationManager;
import com.fooddelivery.persistence.DriverRepository;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;
import com.fooddelivery.strategy.AutomaticPricingStrategy;
import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class OrderService {

    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;
    private final NotificationManager notificationManager;
    private final Clock clock;
    private final DriverRepository driverRepository;

    public OrderService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            NotificationManager notificationManager) {

        this(
                orderRepository,
                restaurantRepository,
                notificationManager,
                Clock.systemDefaultZone(),
                null);
    }

    public OrderService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            NotificationManager notificationManager,
            Clock clock) {

        this(
                orderRepository,
                restaurantRepository,
                notificationManager,
                clock,
                null);
    }

    public OrderService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            NotificationManager notificationManager,
            Clock clock,
            DriverRepository driverRepository) {

        if (orderRepository == null
                || restaurantRepository == null
                || notificationManager == null
                || clock == null) {

            throw new IllegalArgumentException(
                    "Repositories, notification manager and clock are required.");
        }

        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.notificationManager = notificationManager;
        this.clock = clock;
        this.driverRepository = driverRepository;
    }

    private PricingStrategy automaticPricingStrategy() {
        int currentHour = LocalDateTime.now(clock).getHour();

        return new AutomaticPricingStrategy(
                () -> currentHour);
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
                automaticPricingStrategy());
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

        Restaurant restaurant = requireRestaurant(
                restaurantId,
                deliveryZone,
                deliveryAddress);

        Order order = new StandardOrder(
                UUID.randomUUID().toString(),
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                distanceKm,
                deliveryFeeStrategy,
                pricingStrategy);

        return validateAndSave(order);
    }

    public Order placeExpressOrder(
            User customer,
            String restaurantId,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            BigDecimal expressFee) {

        Restaurant restaurant = requireRestaurant(
                restaurantId,
                deliveryZone,
                deliveryAddress);

        Order order = new ExpressOrder(
                UUID.randomUUID().toString(),
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                calculateDistanceForZone(deliveryZone),
                new DistanceBasedDeliveryFeeStrategy(),
                expressFee,
                automaticPricingStrategy());

        return validateAndSave(order);
    }

    public Order placeScheduledOrder(
            User customer,
            String restaurantId,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            LocalDateTime scheduledDeliveryTime) {

        Restaurant restaurant = requireRestaurant(
                restaurantId,
                deliveryZone,
                deliveryAddress);

        Order order = new ScheduledOrder(
                UUID.randomUUID().toString(),
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                calculateDistanceForZone(deliveryZone),
                new DistanceBasedDeliveryFeeStrategy(),
                automaticPricingStrategy(),
                scheduledDeliveryTime,
                clock);

        return validateAndSave(order);
    }

    private Restaurant requireRestaurant(
            String restaurantId,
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

        if (!restaurant.isZoneAllowed(deliveryZone)) {
            throw new IllegalArgumentException(
                    "Delivery address is out of the restaurant's allowed zones.");
        }

        return restaurant;
    }

    private Order validateAndSave(Order order) {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Order is required.");
        }

        Restaurant restaurant = requireRestaurant(
                order.getRestaurant().getId(),
                order.getDeliveryZone(),
                order.getDeliveryAddress());

        if (restaurant != order.getRestaurant()) {
            throw new IllegalArgumentException(
                    "Order must use the restaurant stored in the repository.");
        }

        if (!restaurant.isOpen()) {
            throw new IllegalArgumentException(
                    "Restaurant is closed.");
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

    public void placeOrderDirectly(Order order) {
        validateAndSave(order);
    }

    public Order placeOrderDirectly1(Order order) {
        return validateAndSave(order);
    }

    public double calculateDistanceForZone(String zone) {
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

        if (nextStatus == OrderStatus.OUT_FOR_DELIVERY) {
            if (order.getAssignedDriver() == null) {
                throw new IllegalStateException(
                        "Assign a driver before sending the order for delivery.");
            }
        }

        order.setStatus(nextStatus);

        orderRepository.save();

        if (driverRepository != null) {
            driverRepository.save();
        }

        notificationManager.notifyStatusChanged(
                order, nextStatus);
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