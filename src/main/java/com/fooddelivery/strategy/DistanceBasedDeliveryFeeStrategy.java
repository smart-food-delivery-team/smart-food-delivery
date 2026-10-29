package com.fooddelivery.strategy;
import java.math.BigDecimal;

public class DistanceBasedDeliveryFeeStrategy implements DeliveryFeeStrategy {
    @Override
    public BigDecimal calculateDeliveryFee(double distanceKm) {
        if (distanceKm < 0) {
            throw new IllegalArgumentException("Distance cannot be negative.");
        }
        if (distanceKm <= 3.0) {
            return BigDecimal.valueOf(5.00);  // رسوم المنطقة القريبة
        } else if (distanceKm <= 6.0) {
            return BigDecimal.valueOf(10.00); // رسوم المنطقة المتوسطة
        } else {
            return BigDecimal.valueOf(18.00); // رسوم المناطق البعيدة
        }
    }
}