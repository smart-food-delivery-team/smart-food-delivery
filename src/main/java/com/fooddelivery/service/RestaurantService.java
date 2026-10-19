package com.fooddelivery.service;

import java.util.List;
import java.util.stream.Collectors;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.persistence.RestaurantRepository;

public class RestaurantService {
    private final RestaurantRepository repository;

    public RestaurantService(RestaurantRepository repository) {
        this.repository = repository;
    }

    // US1.2: عرض المطاعم المفتوحة فقط وإخفاء المغلقة
    public List<Restaurant> getOpenRestaurants() {
        return repository.findAll().stream()
                .filter(Restaurant::isOpen)
                .collect(Collectors.toList());
    }

    // US1.3: عرض الأصناف المتوفرة داخل منيو مطعم معين فقط
    public List<MenuItem> getAvailableMenu(String restaurantId) {
        return repository.findById(restaurantId)
                .map(restaurant -> restaurant.getMenu().stream()
                        .filter(MenuItem::isAvailable)
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }
}