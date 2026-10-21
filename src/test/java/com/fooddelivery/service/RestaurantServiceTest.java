package com.fooddelivery.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.persistence.RestaurantRepository;

public class RestaurantServiceTest {

    private RestaurantService restaurantService;

    @BeforeEach
    void setUp() {
        RestaurantRepository repository = new RestaurantRepository();

        // مطعم مفتوح مع عناصر منيو متاحة وغير متاحة
        Restaurant openRestaurant = new Restaurant("1", "Pizza Palace", true);
        openRestaurant.addMenuItem(new MenuItem("m1", "Margherita Pizza", 10.5, true));
        openRestaurant.addMenuItem(new MenuItem("m2", "Pepperoni Pizza", 12.5, true));
        openRestaurant.addMenuItem(new MenuItem("m3", "Out of Stock Pizza", 15.0, false));

        // مطعم مغلق
        Restaurant closedRestaurant = new Restaurant("2", "Closed Diner", false);
        closedRestaurant.addMenuItem(new MenuItem("m4", "Burger", 8.0, true));

        repository.add(openRestaurant);
        repository.add(closedRestaurant);

        restaurantService = new RestaurantService(repository);
    }

    @Test
    void onlyOpenRestaurantsAreDisplayed() {
        List<Restaurant> openRestaurants = restaurantService.getOpenRestaurants();

        assertEquals(1, openRestaurants.size());
        assertEquals("Pizza Palace", openRestaurants.get(0).getName());
    }

    @Test
    void onlyAvailableMenuItemsAreDisplayed() {
        List<MenuItem> availableItems = restaurantService.getAvailableMenu("1");

        assertEquals(2, availableItems.size());
        assertTrue(availableItems.stream().allMatch(MenuItem::isAvailable));
    }

    @Test
    void emptyListReturnedForUnknownRestaurantMenu() {
        List<MenuItem> availableItems = restaurantService.getAvailableMenu("unknown_id");

        assertTrue(availableItems.isEmpty());
    }
}