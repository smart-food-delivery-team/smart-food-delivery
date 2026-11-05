package com.fooddelivery.persistence;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Restaurant;

public class RestaurantRepository {

    private final Map<String, Restaurant> restaurants =
            new LinkedHashMap<>();

    private final TextFileStorage storage;

    public RestaurantRepository() {
        storage = null;
    }

    public RestaurantRepository(Path filePath) {
        storage = new TextFileStorage(filePath);
        load();
    }

    public void add(Restaurant restaurant) {
        if (restaurant == null) {
            throw new IllegalArgumentException(
                    "Restaurant is required.");
        }

        Restaurant previous = restaurants.put(
                restaurant.getId(), restaurant);

        try {
            save();

        } catch (RuntimeException error) {
            if (previous == null) {
                restaurants.remove(restaurant.getId());
            } else {
                restaurants.put(previous.getId(), previous);
            }

            throw error;
        }
    }

    public List<Restaurant> findAll() {
        return new ArrayList<>(restaurants.values());
    }

    public Optional<Restaurant> findById(String id) {
        return Optional.ofNullable(restaurants.get(id));
    }

    public void save() {
        if (storage == null) {
            return;
        }

        Properties data = new Properties();

        data.setProperty("format.version", "1");

        data.setProperty(
                "restaurant.count",
                Integer.toString(restaurants.size()));

        int index = 0;

        for (Restaurant restaurant : restaurants.values()) {
            String prefix = "restaurant." + index + ".";

            data.setProperty(prefix + "id", restaurant.getId());
            data.setProperty(prefix + "name", restaurant.getName());

            data.setProperty(
                    prefix + "open",
                    Boolean.toString(restaurant.isOpen()));

            data.setProperty(
                    prefix + "x",
                    Double.toString(restaurant.getX()));

            data.setProperty(
                    prefix + "y",
                    Double.toString(restaurant.getY()));

            List<MenuItem> menu = restaurant.getMenu();

            data.setProperty(
                    prefix + "menu.count",
                    Integer.toString(menu.size()));

            for (int itemIndex = 0;
                    itemIndex < menu.size();
                    itemIndex++) {

                MenuItem item = menu.get(itemIndex);

                String itemPrefix =
                        prefix + "menu." + itemIndex + ".";

                data.setProperty(itemPrefix + "id", item.getId());
                data.setProperty(itemPrefix + "name", item.getName());

                data.setProperty(
                        itemPrefix + "price",
                        Double.toString(item.getPrice()));

                data.setProperty(
                        itemPrefix + "available",
                        Boolean.toString(item.isAvailable()));
            }

            index++;
        }

        try {
            StringWriter writer = new StringWriter();

            data.store(
                    writer,
                    "Smart Food Delivery - Restaurants and Menus");

            storage.writeLines(
                    writer.toString().lines().toList());

        } catch (IOException error) {
            throw new UncheckedIOException(
                    "Could not prepare restaurant data.",
                    error);
        }
    }

    private void load() {
        List<String> lines = storage.readLines();

        if (lines.isEmpty()) {
            return;
        }

        Properties data = new Properties();

        try {
            data.load(new StringReader(
                    String.join("\n", lines)));

            if (!"1".equals(required(data, "format.version"))) {
                throw new IllegalArgumentException(
                        "Unsupported restaurant file version.");
            }

            int count = readCount(data, "restaurant.count");

            Map<String, Restaurant> loadedRestaurants =
                    new LinkedHashMap<>();

            for (int index = 0; index < count; index++) {
                String prefix = "restaurant." + index + ".";

                Restaurant restaurant = readRestaurant(
                        data, prefix);

                if (loadedRestaurants.putIfAbsent(
                        restaurant.getId(), restaurant) != null) {

                    throw new IllegalArgumentException(
                            "Duplicate restaurant ID in file.");
                }
            }

            restaurants.putAll(loadedRestaurants);

        } catch (IOException | IllegalArgumentException error) {
            throw new IllegalStateException(
                    "Could not load restaurants. "
                            + "Check the restaurant data file.",
                    error);
        }
    }

    private Restaurant readRestaurant(
            Properties data,
            String prefix) {

        Restaurant restaurant = new Restaurant(
                required(data, prefix + "id"),
                required(data, prefix + "name"),
                readBoolean(data, prefix + "open"),
                Double.parseDouble(required(data, prefix + "x")),
                Double.parseDouble(required(data, prefix + "y")));

        int menuCount = readCount(
                data, prefix + "menu.count");

        for (int index = 0; index < menuCount; index++) {
            String itemPrefix =
                    prefix + "menu." + index + ".";

            double price = Double.parseDouble(
                    required(data, itemPrefix + "price"));

            if (!Double.isFinite(price) || price <= 0) {
                throw new IllegalArgumentException(
                        "Menu price must be finite and positive.");
            }

            MenuItem item = new MenuItem(
                    required(data, itemPrefix + "id"),
                    required(data, itemPrefix + "name"),
                    price,
                    readBoolean(data, itemPrefix + "available"));

            restaurant.addMenuItem(item);
        }

        return restaurant;
    }

    private int readCount(
            Properties data,
            String key) {

        int count = Integer.parseInt(required(data, key));

        if (count < 0) {
            throw new IllegalArgumentException(
                    "Count must not be negative: " + key);
        }

        return count;
    }

    private boolean readBoolean(
            Properties data,
            String key) {

        String value = required(data, key);

        if ("true".equals(value)) {
            return true;
        }

        if ("false".equals(value)) {
            return false;
        }

        throw new IllegalArgumentException(
                "Invalid boolean value: " + key);
    }

    private String required(
            Properties data,
            String key) {

        String value = data.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing restaurant property: " + key);
        }

        return value;
    }
}