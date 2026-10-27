package com.fooddelivery.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class Payment {

    private final String id;
    private final String orderId;
    private final BigDecimal amountDue;
    private final BigDecimal amountReceived;
    private final BigDecimal change;

    public Payment(
            String id,
            String orderId,
            BigDecimal amountDue,
            BigDecimal amountReceived) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Payment ID is required.");
        }

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "Order ID is required.");
        }

        BigDecimal validAmountDue = validateMoney(
                amountDue, "Amount due");

        BigDecimal validAmountReceived = validateMoney(
                amountReceived, "Amount received");

        if (validAmountDue.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Amount due must be greater than zero.");
        }

        if (validAmountReceived.compareTo(validAmountDue) < 0) {
            throw new IllegalArgumentException(
                    "Received amount is less than the amount due.");
        }

        this.id = id;
        this.orderId = orderId;
        this.amountDue = validAmountDue;
        this.amountReceived = validAmountReceived;
        this.change = validAmountReceived.subtract(validAmountDue);
    }

    private static BigDecimal validateMoney(
            BigDecimal amount,
            String fieldName) {

        if (amount == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required.");
        }

        if (amount.signum() < 0) {
            throw new IllegalArgumentException(
                    fieldName + " must not be negative.");
        }

        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);

        } catch (ArithmeticException error) {
            throw new IllegalArgumentException(
                    fieldName + " must have at most two decimal places.");
        }
    }

    public String getId() {
        return id;
    }

    public String getOrderId() {
        return orderId;
    }

    public BigDecimal getAmountDue() {
        return amountDue;
    }

    public BigDecimal getAmountReceived() {
        return amountReceived;
    }

    public BigDecimal getChange() {
        return change;
    }

    public PaymentStatus getStatus() {
        return PaymentStatus.PAID;
    }
}