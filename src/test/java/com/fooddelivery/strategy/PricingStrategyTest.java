package com.fooddelivery.strategy;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

public class PricingStrategyTest {

    @Test
    void testDiscountPreventNegativeTotal() {
        // مجموع الأكل والتوصيل = 30، والخصم كبير جداً = 50
        PricingStrategy discountStrategy = new DiscountPricingStrategy(BigDecimal.valueOf(50.00));
        BigDecimal finalTotal = discountStrategy.applyPricing(BigDecimal.valueOf(20.00), BigDecimal.valueOf(10.00));
        
        // يجب أن يتوقف عند الصفر ولا يصبح سالباً
        assertEquals(0, finalTotal.compareTo(BigDecimal.ZERO));
    }
}