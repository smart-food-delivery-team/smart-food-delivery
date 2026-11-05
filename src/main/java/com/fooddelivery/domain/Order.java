package com.fooddelivery.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;

public class Order {

    private final String id;
    private final User customer;
    private final Restaurant restaurant;
    private final List<OrderItem> items;

    private final String deliveryZone;
    private final String deliveryAddress;
    private final double deliveryDistanceKm;
    private final int totalItemQuantity;

    private final BigDecimal subtotal;
    private final BigDecimal deliveryFee;
    private final BigDecimal total;

    private OrderStatus status;
    private Driver assignedDriver;
    private Payment payment;

    public Order(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryAddress) {

        this(
                id,
                customer,
                restaurant,
                items,
                deliveryAddress,
                deliveryAddress,
                2.0,
                new DistanceBasedDeliveryFeeStrategy(),
                new PricingStrategy.RegularPricingStrategy());
    }

    public Order(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress) {

        this(
                id,
                customer,
                restaurant,
                items,
                deliveryZone,
                deliveryAddress,
                2.0,
                new DistanceBasedDeliveryFeeStrategy(),
                new PricingStrategy.RegularPricingStrategy());
    }

    public Order(
            String id,
            User customer,
            Restaurant restaurant,
            List<OrderItem> items,
            String deliveryZone,
            String deliveryAddress,
            double distanceKm,
            DeliveryFeeStrategy deliveryFeeStrategy,
            PricingStrategy pricingStrategy) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Order ID is required.");
        }

        if (customer == null
                || customer.getRole() != UserRole.CUSTOMER) {
            throw new IllegalArgumentException(
                    "A customer account is required.");
        }

        if (restaurant == null) {
            throw new IllegalArgumentException(
                    "Restaurant is required.");
        }

        if (!restaurant.isOpen()) {
            throw new IllegalArgumentException(
                    "Restaurant is closed.");
        }

        if (deliveryZone == null || deliveryZone.isBlank()) {
            throw new IllegalArgumentException(
                    "Delivery zone is required.");
        }

        if (deliveryAddress == null || deliveryAddress.isBlank()) {
            throw new IllegalArgumentException(
                    "Delivery address is required.");
        }

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "Order must contain at least one item.");
        }

        if (!Double.isFinite(distanceKm) || distanceKm < 0) {
            throw new IllegalArgumentException(
                    "Delivery distance must be finite and nonnegative.");
        }

        if (deliveryFeeStrategy == null) {
            throw new IllegalArgumentException(
                    "Delivery fee strategy is required.");
        }

        if (pricingStrategy == null) {
            throw new IllegalArgumentException(
                    "Pricing strategy is required.");
        }

        List<OrderItem> copiedItems = new ArrayList<>(items);
        List<MenuItem> restaurantMenu = restaurant.getMenu();

        BigDecimal calculatedSubtotal = BigDecimal.ZERO;
        int calculatedQuantity = 0;

        for (OrderItem item : copiedItems) {
            if (item == null) {
                throw new IllegalArgumentException(
                        "Order item must not be null.");
            }

            if (!restaurantMenu.contains(item.getMenuItem())) {
                throw new IllegalArgumentException(
                        "Item does not belong to this restaurant.");
            }

            if (!item.getMenuItem().isAvailable()) {
                throw new IllegalArgumentException(
                        "Order contains an unavailable item.");
            }

            calculatedSubtotal = calculatedSubtotal.add(
                    item.getSubtotal());

            try {
                calculatedQuantity = Math.addExact(
                        calculatedQuantity,
                        item.getQuantity());
            } catch (ArithmeticException error) {
                throw new IllegalArgumentException(
                        "Total item quantity is too large.");
            }
        }

        BigDecimal calculatedDeliveryFee =
                deliveryFeeStrategy.calculateDeliveryFee(distanceKm);

        if (calculatedDeliveryFee == null
                || calculatedDeliveryFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Delivery fee must not be null or negative.");
        }

        BigDecimal calculatedTotal = pricingStrategy.applyPricing(
                calculatedSubtotal,
                calculatedDeliveryFee);

        if (calculatedTotal == null || calculatedTotal.signum() < 0) {
            throw new IllegalArgumentException(
                    "Order total must not be null or negative.");
        }

        this.id = id;
        this.customer = customer;
        this.restaurant = restaurant;
        this.items = List.copyOf(copiedItems);

        this.deliveryZone = deliveryZone.trim();
        this.deliveryAddress = deliveryAddress.trim();
        this.deliveryDistanceKm = distanceKm;
        this.totalItemQuantity = calculatedQuantity;

        this.subtotal = calculatedSubtotal;
        this.deliveryFee = calculatedDeliveryFee;
        this.total = calculatedTotal;

        this.status = OrderStatus.PENDING;
    }

    public OrderType getOrderType() {
        return OrderType.STANDARD;
    }

    public String getId() {
        return id;
    }

    public User getCustomer() {
        return customer;
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public String getDeliveryZone() {
        return deliveryZone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public double getDeliveryDistanceKm() {
        return deliveryDistanceKm;
    }

    public int getTotalItemQuantity() {
        return totalItemQuantity;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Driver getAssignedDriver() {
        return assignedDriver;
    }

    public Payment getPayment() {
        return payment;
    }

    public PaymentStatus getPaymentStatus() {
        return payment == null
                ? PaymentStatus.UNPAID
                : PaymentStatus.PAID;
    }

    public void recordPayment(Payment newPayment) {
        if (newPayment == null) {
            throw new IllegalArgumentException(
                    "Payment is required.");
        }

        if (status == OrderStatus.CANCELLED
                || status == OrderStatus.DELIVERED) {
            throw new IllegalStateException(
                    "Cannot pay for an order in status "
                            + status + ".");
        }

        if (payment != null) {
            throw new IllegalStateException(
                    "Order has already been paid.");
        }

        if (!id.equals(newPayment.getOrderId())) {
            throw new IllegalArgumentException(
                    "Payment belongs to another order.");
        }

        if (total.compareTo(newPayment.getAmountDue()) != 0) {
            throw new IllegalArgumentException(
                    "Payment amount does not match the order total.");
        }

        payment = newPayment;
    }

    public void assignDriver(Driver driver) {
        if (driver == null) {
            throw new IllegalArgumentException(
                    "Driver is required.");
        }

        if (status == OrderStatus.CANCELLED
                || status == OrderStatus.DELIVERED
                || status == OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException(
                    "Cannot assign a driver to an order in status "
                            + status + ".");
        }

        if (assignedDriver != null) {
            throw new IllegalStateException(
                    "Order already has an assigned driver.");
        }

        if (!driver.isAvailable()) {
            throw new IllegalStateException(
                    "Driver is not available.");
        }

        if (!driver.canDeliver(
                deliveryDistanceKm, totalItemQuantity)) {
            throw new IllegalStateException(
                    "Driver cannot deliver this order because "
                            + "of distance, capacity or remaining range.");
        }

        driver.markBusy();
        assignedDriver = driver;
    }

    public void setStatus(OrderStatus nextStatus) {
        if (nextStatus == null) {
            throw new IllegalArgumentException(
                    "Order status is required.");
        }

        if (nextStatus == OrderStatus.CANCELLED
                && payment != null) {
            throw new IllegalStateException(
                    "Cannot cancel a paid order without a refund.");
        }

        boolean allowed;

        switch (status) {
            case PENDING:
                allowed = nextStatus == OrderStatus.CONFIRMED
                        || nextStatus == OrderStatus.CANCELLED;
                break;

            case CONFIRMED:
                allowed = nextStatus == OrderStatus.PREPARING;
                break;

            case PREPARING:
                allowed = nextStatus == OrderStatus.READY;
                break;

            case READY:
                allowed = nextStatus == OrderStatus.OUT_FOR_DELIVERY;
                break;

            case OUT_FOR_DELIVERY:
                allowed = nextStatus == OrderStatus.DELIVERED;
                break;

            default:
                allowed = false;
        }

        if (!allowed) {
            throw new IllegalStateException(
                    "Cannot change order status from "
                            + status + " to " + nextStatus + ".");
        }

        if (nextStatus == OrderStatus.DELIVERED
                && getPaymentStatus() != PaymentStatus.PAID) {
            throw new IllegalStateException(
                    "Record cash payment before marking the order as delivered.");
        }

        if ((nextStatus == OrderStatus.CANCELLED
                || nextStatus == OrderStatus.DELIVERED)
                && assignedDriver != null) {
            assignedDriver.markAvailable();
        }

        this.status = nextStatus;
    }
}