package com.fooddelivery.strategy;

import java.math.BigDecimal;

public interface PricingStrategy {
    BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee);

    class RegularPricingStrategy implements PricingStrategy {
        @Override
        public BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee) {
            if (subtotal == null || deliveryFee == null) {
                throw new IllegalArgumentException("Subtotal and delivery fee are required.");
            }
            return subtotal.add(deliveryFee);
        }
    }

    class PeakHoursPricingStrategy implements PricingStrategy {
        private final TimeProvider timeProvider;
        private final BigDecimal peakSurcharge;

        public PeakHoursPricingStrategy(TimeProvider timeProvider, BigDecimal peakSurcharge) {
            if (timeProvider == null || peakSurcharge == null) {
                throw new IllegalArgumentException("Time provider and peak surcharge are required.");
            }
            this.timeProvider = timeProvider;
            this.peakSurcharge = peakSurcharge;
        }

        @Override
        public BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee) {
            if (subtotal == null || deliveryFee == null) {
                throw new IllegalArgumentException("Subtotal and delivery fee are required.");
            }

            int currentHour = timeProvider.getCurrentHour();
            boolean isPeak = (currentHour >= 18 && currentHour <= 21);

            BigDecimal total = subtotal.add(deliveryFee);
            if (isPeak) {
                total = total.add(peakSurcharge);
            }
            return total;
        }
    }

    class FastDeliveryPricingStrategy implements PricingStrategy {
        private final BigDecimal expressFee;

        public FastDeliveryPricingStrategy(BigDecimal expressFee) {
            if (expressFee == null || expressFee.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Valid express fee is required.");
            }
            this.expressFee = expressFee;
        }

        @Override
        public BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee) {
            if (subtotal == null || deliveryFee == null) {
                throw new IllegalArgumentException("Subtotal and delivery fee are required.");
            }
            return subtotal.add(deliveryFee).add(expressFee);
        }
    }

    class DiscountPricingStrategy implements PricingStrategy {
        private final BigDecimal discountAmount;
        private final BigDecimal minSubtotalForDiscount; // شرط الحد الأدنى للاستفادة من العرض

        public DiscountPricingStrategy(BigDecimal discountAmount, BigDecimal minSubtotalForDiscount) {
            if (discountAmount == null || discountAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Valid discount amount is required.");
            }
            if (minSubtotalForDiscount == null) {
                this.minSubtotalForDiscount = BigDecimal.ZERO;
            } else {
                this.minSubtotalForDiscount = minSubtotalForDiscount;
            }
            this.discountAmount = discountAmount;
        }

        @Override
        public BigDecimal applyPricing(BigDecimal subtotal, BigDecimal deliveryFee) {
            if (subtotal == null || deliveryFee == null) {
                throw new IllegalArgumentException("Subtotal and delivery fee are required.");
            }

            BigDecimal effectiveDiscount = BigDecimal.ZERO;

            if (subtotal.compareTo(minSubtotalForDiscount) >= 0) {
                effectiveDiscount = discountAmount;
            } else {
                effectiveDiscount = BigDecimal.ZERO;
            }

            BigDecimal discountedSubtotal = subtotal.subtract(effectiveDiscount);
            if (discountedSubtotal.compareTo(BigDecimal.ZERO) < 0) {
                discountedSubtotal = BigDecimal.ZERO;
            }
            
            return discountedSubtotal.add(deliveryFee);
        }
    }
}