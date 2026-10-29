package com.fooddelivery.strategy;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

public class PeakHoursPricingStrategyTest {

    @Test
    void testPeakHourSurchargeApplied() {
        TimeProvider timeProviderMock = Mockito.mock(TimeProvider.class);
        when(timeProviderMock.getCurrentHour()).thenReturn(19);

        PricingStrategy peakStrategy = new PeakHoursPricingStrategy(timeProviderMock, BigDecimal.valueOf(5.00));
        
        BigDecimal total = peakStrategy.applyPricing(BigDecimal.valueOf(50.00), BigDecimal.valueOf(10.00));
        
        assertEquals(0, total.compareTo(BigDecimal.valueOf(65.00)));
    }
}