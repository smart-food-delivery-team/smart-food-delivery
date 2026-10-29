package com.fooddelivery.strategy;

import java.math.BigDecimal;

public class RegularPricingStrategy implements PricingStrategy {
    @Override
    public BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee) {
        return subtotal.add(deliveryFee);
    }
}