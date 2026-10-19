package com.fooddelivery.persistence;

import java.util.*;
import com.fooddelivery.domain.Restaurant;

public class RestaurantRepository {
    private final Map<String, Restaurant> restaurants = new HashMap<>();

    public void add(Restaurant restaurant) {
        if (restaurant == null) {
            throw new IllegalArgumentException("Restaurant is required.");
        }
        restaurants.put(restaurant.getId(), restaurant);
    }

    public List<Restaurant> findAll() {
        return new ArrayList<>(restaurants.values());
    }

    public Optional<Restaurant> findById(String id) {
        return Optional.ofNullable(restaurants.get(id));
    }
}