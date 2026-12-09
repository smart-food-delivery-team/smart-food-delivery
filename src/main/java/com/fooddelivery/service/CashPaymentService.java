package com.fooddelivery.service;

import java.math.BigDecimal;
import java.util.UUID;

import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.Payment;
import com.fooddelivery.domain.PaymentStatus;
import com.fooddelivery.persistence.OrderRepository;

public class CashPaymentService implements PaymentService {

    private final OrderRepository orderRepository;

    public CashPaymentService(OrderRepository orderRepository) {
        if (orderRepository == null) {
            throw new IllegalArgumentException(
                    "Order repository is required.");
        }

        this.orderRepository = orderRepository;
    }

    @Override
    public Payment pay(
            String orderId,
            BigDecimal amountReceived) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "Order ID is required.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found."));

        if (order.getStatus() == OrderStatus.CANCELLED
                || order.getStatus() == OrderStatus.DELIVERED) {

            throw new IllegalStateException(
                    "Cannot pay for an order in status "
                            + order.getStatus() + ".");
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException(
                    "Order has already been paid.");
        }

        Payment payment = new Payment(
                UUID.randomUUID().toString(),
                order.getId(),
                order.getTotal(),
                amountReceived);
        BigDecimal change = payment.getChange();
        order.recordPayment(payment);

        orderRepository.save();

        return payment;
    }
}