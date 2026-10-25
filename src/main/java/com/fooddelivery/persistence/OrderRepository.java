package com.fooddelivery.persistence;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fooddelivery.domain.Order;

public class OrderRepository {

    private final Map<String, Order> orders = new LinkedHashMap<>();

    public void add(Order order) {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Order is required.");
        }

        if (orders.containsKey(order.getId())) {
            throw new IllegalArgumentException(
                    "Order ID already exists.");
        }

        orders.put(order.getId(), order);
    }

    public Optional<Order> findById(String id) {
        return Optional.ofNullable(orders.get(id));
    }

    public List<Order> findAll() {
        return new ArrayList<>(orders.values());
    }

    public List<Order> findByCustomerUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer username is required.");
        }

        List<Order> customerOrders = new ArrayList<>();

        for (Order order : orders.values()) {
            if (order.getCustomer().getUsername().equals(username)) {
                customerOrders.add(order);
            }
        }

        return customerOrders;
    }

	public void save(Order order) {
		// TODO Auto-generated method stub
		
	}
}