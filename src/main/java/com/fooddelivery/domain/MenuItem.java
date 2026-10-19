package com.fooddelivery.domain;

public class MenuItem {
    private final String id;
    private final String name;
    private final double price;
    private final boolean available;

    public MenuItem(String id, String name, double price, boolean available) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Item name must not be blank.");
        }
        if (price <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }
        this.id = id;
        this.name = name;
        this.price = price;
        this.available = available;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public boolean isAvailable() { return available; }
}