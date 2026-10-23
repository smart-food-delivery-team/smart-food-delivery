package com.fooddelivery.domain;

import java.util.ArrayList;
import java.util.List;

public class Restaurant {
    private final String id;
    private final String name;
    private final boolean open;
    private final List<MenuItem> menu = new ArrayList<>();

    public Restaurant(String id, String name, boolean open) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Restaurant name must not be blank.");
        }
        this.id = id;
        this.name = name;
        this.open = open;
    }

    public void addMenuItem(MenuItem item) {
        if (item != null) {
            menu.add(item);
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public boolean isOpen() { return open; }
    public List<MenuItem> getMenu() { return new ArrayList<>(menu); }
    private double minOrderAmount = 15.0; // القيمة التجريبية
    private List<String> allowedZones = List.of("Downtown", "University Campus", "City Center");

    // مع دوال الـ Getters والـ Setters والتحقق
    public boolean isZoneAllowed(String zone) {
        if (zone == null) return false;
        return allowedZones.contains(zone.trim());
    }

    public double getMinOrderAmount() {
        return minOrderAmount;
    }

	public List<String> getAllowedZones() {
		// TODO Auto-generated method stub
		return null;
	}
}