package com.fooddelivery.service;

import java.util.List;
import java.util.UUID;

import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.User;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;

public class OrderService {

    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;

    private static final double DEFAULT_MIN_ORDER_AMOUNT = 15.0;

    public OrderService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository) {

        if (orderRepository == null || restaurantRepository == null) {
            throw new IllegalArgumentException(
                    "Order and restaurant repositories are required.");
        }

        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
    }

    public Order placeOrder(
            User customer,
            String restaurantId,
            List<OrderItem> items,
            String deliveryAddress) {

        if (restaurantId == null || restaurantId.isBlank()) {
            throw new IllegalArgumentException(
                    "Restaurant ID is required.");
        }

        if (deliveryAddress == null || deliveryAddress.isBlank()) {
            throw new IllegalArgumentException(
                    "Delivery address cannot be empty.");
        }

        var restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Restaurant not found."));

        if (!restaurant.isZoneAllowed(deliveryAddress)) {
            throw new IllegalArgumentException(
                    "Delivery address is out of the restaurant's allowed zones.");
        }

        double orderTotal = calculateItemsTotal(items);
        double minAmount = restaurant.getMinOrderAmount() > 0 
                ? restaurant.getMinOrderAmount() 
                : DEFAULT_MIN_ORDER_AMOUNT;
                
        if (orderTotal < minAmount) {
            throw new IllegalArgumentException(
                    "Order total is less than the restaurant's minimum order amount (" + minAmount + ").");
        }

        String orderId = UUID.randomUUID().toString();

        Order order = new Order(
                orderId,
                customer,
                restaurant,
                items,
                deliveryAddress);

        order.setStatus(OrderStatus.PENDING);

        orderRepository.add(order);

        return order;
    }

    private double calculateItemsTotal(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return 0.0;
        }
        return items.stream()
                .map(OrderItem::getSubtotal)
                .mapToDouble(java.math.BigDecimal::doubleValue)
                .sum();
    }
    public void startPreparing(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING orders can be moved to preparation.");
        }

        // تحويل حالة الطلب إلى PREPARING (بدء التحضير)
        order.setStatus(OrderStatus.PREPARING);
    }

    public void cancelOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("This order is already cancelled.");
        }

        System.out.println("Current Order Status before cancel: " + order.getStatus());

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Cannot cancel order once preparation has started.");
        }
        

        // تعيين الحالة حصرياً إلى CANCELLED وتجنب أي قيم أخرى
        order.setStatus(OrderStatus.CANCELLED);
        
        System.out.println("Order status successfully updated to: " + order.getStatus());
    }
    
    public List<Order> getCustomerOrders(User customer) {
        if (customer == null
                || customer.getRole()
                != com.fooddelivery.domain.UserRole.CUSTOMER) {

            throw new IllegalArgumentException(
                    "A customer account is required.");
        }

        return orderRepository.findByCustomerUsername(
                customer.getUsername());
    }
}