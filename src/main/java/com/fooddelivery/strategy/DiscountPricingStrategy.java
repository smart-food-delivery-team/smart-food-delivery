package com.fooddelivery.strategy;

import java.math.BigDecimal;

class DiscountPricingStrategy implements PricingStrategy {
    private final BigDecimal discountAmount;
    private final BigDecimal minSubtotalForDiscount;

    public DiscountPricingStrategy(BigDecimal discountAmount, BigDecimal minSubtotalForDiscount) {
        this.discountAmount = discountAmount;
        this.minSubtotalForDiscount = minSubtotalForDiscount;
    }

    @Override
    public BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee) {
        BigDecimal effectiveDiscount = BigDecimal.ZERO;

        if (subtotal.compareTo(minSubtotalForDiscount) >= 0) {
            effectiveDiscount = discountAmount;
        }

        BigDecimal discountedSubtotal = subtotal.subtract(effectiveDiscount);
        if (discountedSubtotal.compareTo(BigDecimal.ZERO) < 0) {
            discountedSubtotal = BigDecimal.ZERO;
        }
        return discountedSubtotal.add(deliveryFee);
    }

}
