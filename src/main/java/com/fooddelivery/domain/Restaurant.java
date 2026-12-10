package com.fooddelivery.domain;

import java.util.ArrayList;
import java.util.List;

public class Restaurant {

    private final String id;
    private final String name;
    private final boolean open;

    private final double x;
    private final double y;

    private final List<MenuItem> menu = new ArrayList<>();

    private static final double MIN_ORDER_AMOUNT = 15.0;
    
    private final List<String> allowedZones = List.of(
            "Downtown",
            "University Campus",
            "City Center");

    public Restaurant(String id, String name, boolean open) {
        this(id, name, open, 0, 0);
    }

    public Restaurant(
            String id,
            String name,
            boolean open,
            double x,
            double y) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Restaurant ID is required.");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Restaurant name must not be blank.");
        }

        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException(
                    "Restaurant coordinates must be finite numbers.");
        }

        this.id = id;
        this.name = name;
        this.open = open;
        this.x = x;
        this.y = y;
    }

    public void addMenuItem(MenuItem item) {
        if (item == null) {
            throw new IllegalArgumentException(
                    "Menu item is required.");
        }

        menu.add(item);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isOpen() {
        return open;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public List<MenuItem> getMenu() {
        return new ArrayList<>(menu);
    }

    public double getMinOrderAmount() {
        return MIN_ORDER_AMOUNT;
    }

    public List<String> getAllowedZones() {
        return List.copyOf(allowedZones);
    }

    public boolean isZoneAllowed(String zone) {
        if (zone == null) {
            return false;
        }

        return allowedZones.contains(zone.trim());
    }
}