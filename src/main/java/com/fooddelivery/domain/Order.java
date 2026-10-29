package com.fooddelivery.domain;

import com.fooddelivery.strategy.DeliveryFeeStrategy;
import com.fooddelivery.strategy.PricingStrategy;
import com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy;
import com.fooddelivery.strategy.RegularPricingStrategy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Order {

    private final String id;
    private final User customer;
    private final Restaurant restaurant;
    private final List<OrderItem> items;
    private final String deliveryZone;
    private final String deliveryAddress;
    
    private final BigDecimal subtotal;
    private final BigDecimal deliveryFee;
    private final BigDecimal total;

    private OrderStatus status;
    private Driver assignedDriver;
    private Payment payment;

    // 1. المُنشئ القديم (5 معاملات)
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
                new RegularPricingStrategy());
    }

    // 2. المُنشئ الخاص بالمنطقة والعنوان (6 معاملات) - ضروري لخدمات الطلب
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
                2.0, // مسافة افتراضية تجريبية كمثال
                new DistanceBasedDeliveryFeeStrategy(),
                new RegularPricingStrategy());
    }

    // 3. المُنشئ الشامل الداعم للـ Strategy Pattern (9 معاملات)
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
        }

        // حساب رسوم التوصيل والإجمالي النهائي باستخدام الاستراتيجيات الم تمررة
        BigDecimal calculatedDeliveryFee = deliveryFeeStrategy.calculateDeliveryFee(distanceKm);
        BigDecimal calculatedTotal = pricingStrategy.applyPricing(calculatedSubtotal, calculatedDeliveryFee);

        this.id = id;
        this.customer = customer;
        this.restaurant = restaurant;
        this.items = List.copyOf(copiedItems);
        this.deliveryZone = deliveryZone.trim();
        this.deliveryAddress = deliveryAddress.trim();
        this.subtotal = calculatedSubtotal;
        this.deliveryFee = calculatedDeliveryFee;
        this.total = calculatedTotal;
        this.status = OrderStatus.PENDING;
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

        driver.markBusy();
        assignedDriver = driver;
    }

    public void setStatus(OrderStatus nextStatus) {
        if (nextStatus == null) {
            throw new IllegalArgumentException(
                    "Order status is required.");
        }

        if (nextStatus == OrderStatus.CANCELLED && payment != null) {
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

        if ((nextStatus == OrderStatus.CANCELLED
                || status == OrderStatus.DELIVERED)
                && assignedDriver != null) {

            assignedDriver.markAvailable();
        }

        this.status = nextStatus;
    }
}