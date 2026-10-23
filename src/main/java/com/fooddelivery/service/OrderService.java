package com.fooddelivery.service;

import java.util.List;
import java.util.UUID;

import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.User;
import com.fooddelivery.persistence.OrderRepository;
import com.fooddelivery.persistence.RestaurantRepository;

public class OrderService {

    private final OrderRepository orderRepository;
    private final RestaurantRepository restaurantRepository;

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

        var restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Restaurant not found."));

        String orderId = UUID.randomUUID().toString();

        Order order = new Order(
                orderId,
                customer,
                restaurant,
                items,
                deliveryAddress);

        orderRepository.add(order);

        return order;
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