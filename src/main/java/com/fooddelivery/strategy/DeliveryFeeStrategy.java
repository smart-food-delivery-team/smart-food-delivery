package com.fooddelivery.strategy;
import java.math.BigDecimal;

public interface DeliveryFeeStrategy {
    BigDecimal calculateDeliveryFee(double distanceKm);
}