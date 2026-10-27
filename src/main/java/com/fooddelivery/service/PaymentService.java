package com.fooddelivery.service;

import java.math.BigDecimal;

import com.fooddelivery.domain.Payment;

public interface PaymentService {

    Payment pay(String orderId, BigDecimal amountReceived);
}