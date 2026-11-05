package com.fooddelivery.strategy;

import java.math.BigDecimal;

public interface PricingStrategy {

    BigDecimal applyPricing(
            BigDecimal subtotal,
            BigDecimal deliveryFee);

    class RegularPricingStrategy implements PricingStrategy {

        @Override
        public BigDecimal applyPricing(
                BigDecimal subtotal,
                BigDecimal deliveryFee) {

            if (subtotal == null || deliveryFee == null) {
                throw new IllegalArgumentException(
                        "Subtotal and delivery fee are required.");
            }

            return subtotal.add(deliveryFee);
        }
    }

    class FastDeliveryPricingStrategy implements PricingStrategy {

        private final BigDecimal expressFee;

        public FastDeliveryPricingStrategy(BigDecimal expressFee) {
            if (expressFee == null || expressFee.signum() < 0) {
                throw new IllegalArgumentException(
                        "Valid express fee is required.");
            }

            this.expressFee = expressFee;
        }

        @Override
        public BigDecimal applyPricing(
                BigDecimal subtotal,
                BigDecimal deliveryFee) {

            if (subtotal == null || deliveryFee == null) {
                throw new IllegalArgumentException(
                        "Subtotal and delivery fee are required.");
            }

            return subtotal.add(deliveryFee).add(expressFee);
        }
    }

    class DiscountPricingStrategy implements PricingStrategy {

        private final BigDecimal discountAmount;
        private final BigDecimal minSubtotalForDiscount;

        public DiscountPricingStrategy(
                BigDecimal discountAmount,
                BigDecimal minSubtotalForDiscount) {

            if (discountAmount == null
                    || discountAmount.signum() < 0) {
                throw new IllegalArgumentException(
                        "Valid discount amount is required.");
            }

            if (minSubtotalForDiscount != null
                    && minSubtotalForDiscount.signum() < 0) {
                throw new IllegalArgumentException(
                        "Minimum subtotal must not be negative.");
            }

            this.discountAmount = discountAmount;

            this.minSubtotalForDiscount =
                    minSubtotalForDiscount == null
                            ? BigDecimal.ZERO
                            : minSubtotalForDiscount;
        }

        @Override
        public BigDecimal applyPricing(
                BigDecimal subtotal,
                BigDecimal deliveryFee) {

            if (subtotal == null || deliveryFee == null) {
                throw new IllegalArgumentException(
                        "Subtotal and delivery fee are required.");
            }

            BigDecimal effectiveDiscount = BigDecimal.ZERO;

            if (subtotal.compareTo(minSubtotalForDiscount) >= 0) {
                effectiveDiscount = discountAmount;
            }

            BigDecimal discountedSubtotal =
                    subtotal.subtract(effectiveDiscount)
                            .max(BigDecimal.ZERO);

            return discountedSubtotal.add(deliveryFee);
        }
    }
}