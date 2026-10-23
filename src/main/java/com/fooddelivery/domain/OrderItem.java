package com.fooddelivery.domain;

import java.math.BigDecimal;

public class OrderItem {

    private final MenuItem menuItem;
    private final int quantity;
    private final BigDecimal unitPrice;

    public OrderItem(MenuItem menuItem, int quantity) {
        if (menuItem == null) {
            throw new IllegalArgumentException(
                    "Menu item is required.");
        }

        if (!menuItem.isAvailable()) {
            throw new IllegalArgumentException(
                    "Menu item is unavailable.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        double price = menuItem.getPrice();

        if (!Double.isFinite(price) || price <= 0) {
            throw new IllegalArgumentException(
                    "Item price must be a valid positive number.");
        }

        this.menuItem = menuItem;
        this.quantity = quantity;
        this.unitPrice = BigDecimal.valueOf(price);
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

	public int getPrice() {
		// TODO Auto-generated method stub
		return 0;
	}
}